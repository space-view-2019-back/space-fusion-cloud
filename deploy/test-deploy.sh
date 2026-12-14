#!/usr/bin/env bash
# =============================================================
# 内网测试环境 打包 / 部署 一键脚本
#
# 联网机器（有 Docker + Maven + 能拉到 swr 基础镜像）：
#   TAG=test-1208 ./deploy/test-deploy.sh build     # 编译 jar + 构建并直接产出测试镜像名
#   TAG=test-1208 ./deploy/test-deploy.sh push      # 推到华为云 SWR 的独立测试组织
#   TAG=test-1208 ./deploy/test-deploy.sh save      # 导出成单个 tar（共用一个基础镜像层，不会重复膨胀）
#
# 内网机器（只有 Docker，无外网）：
#   TAG=test-1208 ./deploy/test-deploy.sh load      # 导入镜像
#   TAG=test-1208 NACOS_IP=10.x.x.x REDIS_IP=10.x.x.x ./deploy/test-deploy.sh up
#
# 构建方式是 compose overlay：根目录 docker-compose.yaml 提供 build 上下文，
# deploy/docker-compose.test.yaml 覆盖 image。合并后 build 直接产出
# swr.cn-south-4.myhuaweicloud.com/space-fusion-test/<服务名>:<TAG>，
# 不再二次 retag，也不会覆盖本机的 pro-xxx 标签。
#
# 镜像仓库隔离：
#   - 默认用独立组织 space-fusion-test，和线上 space-fusion 完全分开，
#     权限、老化规则、容量配额互不影响。
#   - 想沿用线上组织只需 REPO_PREFIX=swr.cn-south-1.myhuaweicloud.com/space-fusion，
#     但那样只能靠 test-/pro- tag 前缀区分，容易误部署，不建议。
# =============================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

TAG="${TAG:-test-$(date +%m%d)}"
# 测试镜像独立组织，避免和线上 space-fusion 混仓；要沿用线上组织就覆盖这个变量
REPO_PREFIX="${REPO_PREFIX:-swr.cn-south-4.myhuaweicloud.com/space-fusion-test}"
BUILD_COMPOSE="$ROOT/docker-compose.yaml"
RUN_COMPOSE="$ROOT/deploy/docker-compose.test.yaml"
IMAGE_LIST="$ROOT/deploy/images-$TAG.txt"
TARBALL="${TARBALL:-$ROOT/deploy/images-$TAG.tar}"

log() { echo "[$(date '+%H:%M:%S')] $*"; }

# 开发机（构建/推送）：基础文件 + 测试 overlay
compose_dev() {
  IMAGE_TAG="$TAG" REGISTRY="$REPO_PREFIX" docker compose -f "$BUILD_COMPOSE" -f "$RUN_COMPOSE" "$@"
}

# 内网机（运行）：只有 overlay，不依赖源码目录
compose_run() {
  IMAGE_TAG="$TAG" REGISTRY="$REPO_PREFIX" docker compose -f "$RUN_COMPOSE" "$@"
}

build() {
  log "1/2 Maven 打包（跳过测试）"
  mvn -B -DskipTests package

  log "2/2 compose build -> $REPO_PREFIX/<服务>:$TAG"
  compose_dev build

  compose_dev config --images | sort -u > "$IMAGE_LIST"
  log "产物清单（$IMAGE_LIST）："
  sed 's/^/  /' "$IMAGE_LIST"
}

push() {
  [ -f "$IMAGE_LIST" ] || { echo "缺少 $IMAGE_LIST，请先执行 build"; exit 1; }
  mapfile -t list < "$IMAGE_LIST"
  log "推送 ${#list[@]} 个镜像 -> $REPO_PREFIX（需先 docker login swr.cn-south-4.myhuaweicloud.com）"
  for i in "${list[@]}"; do
    log "  push $i"
    docker push "$i"
  done
}

save() {
  [ -f "$IMAGE_LIST" ] || { echo "缺少 $IMAGE_LIST，请先执行 build"; exit 1; }
  mapfile -t list < "$IMAGE_LIST"
  log "导出 ${#list[@]} 个镜像 -> $TARBALL"
  docker save -o "$TARBALL" "${list[@]}"
  if [ "${GZIP:-0}" = "1" ]; then
    log "gzip 压缩（耗时较长）"
    gzip -f "$TARBALL"
    TARBALL="$TARBALL.gz"
  fi
  ls -lh "$TARBALL"
}

load() {
  local f="$TARBALL"
  if [ ! -f "$f" ]; then
    f="$(ls -1 "$ROOT"/deploy/images-*.tar* 2>/dev/null | tail -1 || true)"
  fi
  [ -n "$f" ] && [ -f "$f" ] || { echo "找不到镜像包 deploy/images-*.tar"; exit 1; }
  log "导入 $f"
  case "$f" in
    *.gz) gunzip -c "$f" | docker load ;;
    *)    docker load -i "$f" ;;
  esac
  docker images --format '{{.Repository}}:{{.Tag}}' | grep -F ":$TAG" || true
}

up() {
  log "启动测试环境（IMAGE_TAG=$TAG，REGISTRY=$REPO_PREFIX）"
  compose_run up -d
  compose_run ps
}

case "${1:-}" in
  build) build ;;
  push)  push ;;
  save)  save ;;
  load)  load ;;
  up)    up ;;
  *) echo "用法: TAG=test-1208 $0 {build|push|save|load|up}"; exit 1 ;;
esac
