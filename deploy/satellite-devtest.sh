#!/usr/bin/env bash
# =============================================================
# 卫星模块 + space-fusion-basic 的 devtest 镜像：批量打包 / 单模块打包 / 推送 / 导出 / 导入
#
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh build               # 批量：11 个模块
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh build sat-basic     # 只打一个
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh push                # 全部推送到 space-fusion-test
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh push sat-basic      # 只推一个
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh save                # 导出成一个 tar
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh load                # 内网导入
#   TAG=devtest-1208 ./deploy/satellite-devtest.sh up                  # 内网 compose 启动
#
# 与生产打包完全隔离：
#   - 不改根目录 docker-compose.yaml，也不改各模块原有 Dockerfile
#   - 测试镜像只打到 space-fusion-test 组织，tag 用 devtest- 前缀
#   - 镜像内 JAVA_OPTS 已烘焙 -Dspring.profiles.active=devtest，
#     即使漏配环境变量也不会连到生产库
#
# sat-image-processor 在 sat-service-suite/pom.xml 里被注释掉、没有 jar 产物，
# 因此不在批量范围内；要打它需先在 pom 里启用该模块。
# =============================================================
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

TAG="${TAG:-devtest-$(date +%m%d)}"
PREFIX="${PREFIX:-swr.cn-south-4.myhuaweicloud.com/space-fusion-test}"
PROFILE="${PROFILE:-devtest}"
STAGE="${STAGE:-devtest-staging}"
DEV_DOCKERFILE="$ROOT/deploy/Dockerfile.devtest"
RUN_COMPOSE="$ROOT/deploy/docker-compose.satellite-devtest.yaml"
IMAGE_LIST="$ROOT/deploy/images-$TAG.txt"
TARBALL="${TARBALL:-$ROOT/deploy/images-$TAG.tar}"

declare -A MODULE_PATH=(
  [space-fusion-gateway]="space-fusion-gateway"
  [space-fusion-basic]="space-fusion-basic"
  [sat-basic]="space-fusion-satellite/sat-basic"
  [sat-information]="space-fusion-satellite/sat-information"
  [sat-instruction]="space-fusion-satellite/sat-instruction"
  [sat-space-dynamics]="space-fusion-satellite/sat-space-dynamics"
  [sat-data-transmission]="space-fusion-satellite/sat-data-transmission"
  [sat-ais-monitor]="space-fusion-satellite/sat-ais-monitor"
  [sat-vehicle]="space-fusion-satellite/sat-vehicle"
  [sat-telemetry-processing]="space-fusion-satellite/sat-telemetry/sat-telemetry-processing"
  [sat-telemetry-statistics]="space-fusion-satellite/sat-telemetry/sat-telemetry-statistics"
)
ALL_SERVICES=(
  space-fusion-gateway
  space-fusion-basic
  sat-basic
  sat-information
  sat-instruction
  sat-space-dynamics
  sat-data-transmission
  sat-ais-monitor
  sat-vehicle
  sat-telemetry-processing
  sat-telemetry-statistics
)

# 少数模块的原 Dockerfile 依赖 Docker Hub（eclipse-temurin 等），
# 拉不到时用这里的替代文件，仍用仓库已在用的 SWR openjdk 基础镜像
declare -A DOCKERFILE_OVERRIDE=(
  [sat-ais-monitor]="$ROOT/deploy/Dockerfile.sat-ais-monitor.swr"
)

log() { echo "[$(date '+%H:%M:%S')] $*"; }

# 没传服务名 = 全部
selected() {
  if [ "$#" -eq 0 ]; then printf '%s\n' "${ALL_SERVICES[@]}"; else printf '%s\n' "$@"; fi
}

validate() {
  local s
  for s in "$@"; do
    if [ -z "${MODULE_PATH[$s]:-}" ]; then
      echo "不支持的服务：$s"
      echo "可选：${ALL_SERVICES[*]}"
      echo "（sat-image-processor 的 maven 模块被注释掉、没有 jar，需先启用）"
      exit 1
    fi
  done
}

build() {
  local -a svcs
  mapfile -t svcs < <(selected "$@")
  validate "${svcs[@]}"

  log "1/3 Maven 打包：${svcs[*]}"
  local -a pl=()
  local s
  for s in "${svcs[@]}"; do pl+=("-pl" "${MODULE_PATH[$s]}"); done
  if [ "${SKIP_MVN:-0}" = "1" ]; then
    log "  SKIP_MVN=1，跳过编译，直接用现有 target/*.jar"
  else
    mvn -B -DskipTests package "${pl[@]}" -am
  fi

  log "2/3 构建各模块原始镜像"
  local -a failed=()
  for s in "${svcs[@]}"; do
    df="${DOCKERFILE_OVERRIDE[$s]:-$ROOT/${MODULE_PATH[$s]}/Dockerfile}"
    log "  [$s] $(basename "$df")"
    if ! docker build -f "$df" -t "$STAGE/$s:latest" "$ROOT/${MODULE_PATH[$s]}"; then
      failed+=("$s")
      log "  构建失败：$s（继续处理其余服务，最后统一汇总）"
    fi
  done

  log "3/3 派生 $PROFILE 镜像 -> $PREFIX/<服务>:$TAG"
  [ -f "$IMAGE_LIST" ] || : > "$IMAGE_LIST"
  for s in "${svcs[@]}"; do
    if [ "${#failed[@]}" -gt 0 ] && printf '%s\n' "${failed[@]}" | grep -qx "$s"; then
      log "  跳过 $s（上一步构建失败）"
      continue
    fi
    dst="$PREFIX/$s:$TAG"
    if ! docker build -f "$DEV_DOCKERFILE" -t "$dst" \
      --build-arg BASE_IMAGE="$STAGE/$s:latest" \
      --build-arg SPRING_PROFILE="$PROFILE" "$ROOT/deploy"; then
      failed+=("$s")
      log "  派生失败：$s"
      continue
    fi
    grep -qxF "$dst" "$IMAGE_LIST" || echo "$dst" >> "$IMAGE_LIST"
    log "  $dst"
  done

  if [ "${#failed[@]}" -gt 0 ]; then
    log "有 ${#failed[@]} 个服务失败：${failed[*]}"
    log "成功的已记录到 $IMAGE_LIST，修完可直接重跑：TAG=$TAG $0 build ${failed[*]}"
    exit 1
  fi
  log "全部完成，已记录到 $IMAGE_LIST"
}

push() {
  local -a svcs
  mapfile -t svcs < <(selected "$@")
  validate "${svcs[@]}"
  log "推送 ${#svcs[@]} 个镜像 -> $PREFIX（需先 docker login swr.cn-south-4.myhuaweicloud.com）"
  local -a failed=() missing=()
  local s img
  for s in "${svcs[@]}"; do
    img="$PREFIX/$s:$TAG"
    if ! docker image inspect "$img" >/dev/null 2>&1; then
      missing+=("$s")
      log "  本地没有 $img，跳过（先 build）"
      continue
    fi
    log "  push $img"
    if ! docker push "$img"; then
      failed+=("$s")
      log "  推送失败：$img"
    fi
  done
  if [ "${#failed[@]}" -gt 0 ]; then
    log "推送失败 ${#failed[@]} 个：${failed[*]}"
    log "可单独重试：TAG=$TAG $0 push ${failed[*]}"
    exit 1
  fi
  if [ "${#missing[@]}" -gt 0 ]; then
    log "未推送 ${#missing[@]} 个（本地缺镜像）：${missing[*]}"
  fi
  log "推送完成"
}

save() {
  local -a imgs
  if [ "$#" -gt 0 ]; then
    local -a svcs
    mapfile -t svcs < <(selected "$@")
    validate "${svcs[@]}"
    local s
    for s in "${svcs[@]}"; do imgs+=("$PREFIX/$s:$TAG"); done
  else
    [ -f "$IMAGE_LIST" ] || { echo "缺少 $IMAGE_LIST，请先执行 build"; exit 1; }
    mapfile -t imgs < "$IMAGE_LIST"
  fi
  log "导出 ${#imgs[@]} 个镜像 -> $TARBALL"
  docker save -o "$TARBALL" "${imgs[@]}"
  if [ "${GZIP:-0}" = "1" ]; then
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
}

up() {
  log "启动 devtest 环境（TAG=$TAG，PREFIX=$PREFIX）"
  TAG="$TAG" PREFIX="$PREFIX" docker compose -f "$RUN_COMPOSE" up -d
  TAG="$TAG" PREFIX="$PREFIX" docker compose -f "$RUN_COMPOSE" ps
}

case "${1:-}" in
  build) shift; build "$@" ;;
  push)  shift; push "$@" ;;
  save)  shift; save "$@" ;;
  load)  load ;;
  up)    up ;;
  *)
    echo "用法: TAG=devtest-1208 $0 {build|push|save|load|up} [服务名...]"
    echo "服务名: ${ALL_SERVICES[*]}"
    exit 1
    ;;
esac
