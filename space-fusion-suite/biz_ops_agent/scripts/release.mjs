#!/usr/bin/env node
/**
 * 生成 Linux 生产发布包（tar.gz）：
 *   构建前后端 → 组装目录 → 安装后端生产依赖 → 打包 → 自检
 *
 * 用法: npm run release
 * 产物: release/biz-ops-agent-<version>-linux.tar.gz
 */
import { spawnSync } from "node:child_process";
import {
  cpSync,
  existsSync,
  lstatSync,
  mkdirSync,
  readFileSync,
  rmSync,
  statSync,
  unlinkSync,
} from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const pkg = JSON.parse(readFileSync(join(root, "package.json"), "utf8"));
const version = pkg.version;
const name = `biz-ops-agent-${version}`;
const outDir = join(root, "release");
const outFile = join(outDir, `${name}-linux.tar.gz`);
const stageRoot = join(tmpdir(), `${name}-stage`);
const stage = join(stageRoot, name);

const npm = process.platform === "win32" ? "npm.cmd" : "npm";

function run(cmd, args, cwd, shell = process.platform === "win32") {
  const r = spawnSync(cmd, args, {
    cwd,
    stdio: "inherit",
    shell,
  });
  if (r.status !== 0) {
    throw new Error(`${cmd} ${args.join(" ")} 失败 (exit ${r.status})`);
  }
}

function copyDir(from, to) {
  cpSync(from, to, { recursive: true });
}

// 1. 构建：前端 -> apps/server/public，后端 -> apps/server/dist
run(npm, ["run", "build"], root);

// 2. 组装发布目录
rmSync(stageRoot, { recursive: true, force: true });
mkdirSync(stage, { recursive: true });

cpSync(join(root, "package.json"), join(stage, "package.json"));
cpSync(join(root, "package-lock.json"), join(stage, "package-lock.json"));
cpSync(join(root, "config"), join(stage, "config"), { recursive: true });
copyDir(join(root, "apps/server/dist"), join(stage, "apps/server/dist"));
copyDir(join(root, "apps/server/public"), join(stage, "apps/server/public"));
cpSync(
  join(root, "apps/server/package.json"),
  join(stage, "apps/server/package.json"),
);
cpSync(join(root, "apps/web/package.json"), join(stage, "apps/web/package.json"));
cpSync(join(root, "scripts/release/start.sh"), join(stage, "start.sh"));
cpSync(join(root, "scripts/release/DEPLOY.md"), join(stage, "DEPLOY.md"));

// 3. 后端生产依赖（仅 server workspace，不含前端依赖）
run(
  npm,
  ["ci", "--omit=dev", "--no-audit", "--no-fund", "-w", "@biz-ops-agent/server"],
  stage,
);

// 4. 删除 npm 生成的工作区链接（Windows 为绝对路径符号链接，Linux 解包后会失效）
const workspaceLink = join(stage, "node_modules/@biz-ops-agent/server");
if (existsSync(workspaceLink)) {
  const st = lstatSync(workspaceLink);
  if (st.isSymbolicLink()) unlinkSync(workspaceLink);
  else rmSync(workspaceLink, { recursive: true, force: true });
}

// 5. 打包
mkdirSync(outDir, { recursive: true });
rmSync(outFile, { force: true });
run("tar", ["-czf", outFile, "-C", stageRoot, name], root, false);

// 6. 自检：解压产物，确认运行所需的关键文件齐全，缺一即视为打包失败
const required = [
  "start.sh",
  "DEPLOY.md",
  "package.json",
  "config/app.config.json",
  "apps/server/dist/index.js",
  "apps/server/public/index.html",
  "node_modules/hono/package.json",
  "node_modules/@earendil-works/pi-agent-core/package.json",
  "node_modules/@earendil-works/pi-ai/package.json",
];
const missing = required.filter((rel) => !existsSync(join(stage, rel)));
if (missing.length > 0) {
  rmSync(stageRoot, { recursive: true, force: true });
  throw new Error(`发布包缺少关键文件：\n  - ${missing.join("\n  - ")}`);
}

// 解压一份独立副本再校验：证明 tar 产物本身可用，
// 而不是只验证了打包前的暂存目录。
const verifyDir = join(tmpdir(), `${name}-verify`);
rmSync(verifyDir, { recursive: true, force: true });
mkdirSync(verifyDir, { recursive: true });
try {
  run("tar", ["-xzf", outFile, "-C", verifyDir], root, false);
  const extracted = join(verifyDir, name);
  const missingInTar = required.filter(
    (rel) => !existsSync(join(extracted, rel)),
  );
  if (missingInTar.length > 0) {
    throw new Error(
      `tar 产物中缺少关键文件：\n  - ${missingInTar.join("\n  - ")}`,
    );
  }
} finally {
  rmSync(verifyDir, { recursive: true, force: true });
}

rmSync(stageRoot, { recursive: true, force: true });

const mb = (statSync(outFile).size / 1024 / 1024).toFixed(1);
console.log(`[release] ${outFile} (${mb} MB)`);
console.log(`[release] 自检通过（${required.length} 项关键文件齐全）`);
console.log("[release] 解压后执行 ./start.sh，配置见 config/app.config.json");
