import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { Type, type Static } from "@sinclair/typebox";
import { Value } from "@sinclair/typebox/value";

const AppConfigSchema = Type.Object({
  /** 部署根路径（nginx 子路径部署时使用），本地留空 */
  rootPath: Type.Optional(Type.String()),
  /** 出站 HTTPS 的证书信任配置 */
  tls: Type.Optional(
    Type.Object({
      /**
       * 额外信任的 CA 证书文件（PEM，可含多张），用于服务端未下发完整证书链的场景。
       * 相对于 config/app.config.json 所在目录解析。
       */
      caFile: Type.Optional(Type.String({ minLength: 1 })),
      /**
       * 跳过证书校验（仅限自签名测试环境）。生产环境禁止开启。
       */
      insecureSkipVerify: Type.Optional(Type.Boolean()),
    }),
  ),
  bizOps: Type.Object({
    baseUrl: Type.String({ minLength: 1 }),
    apiPrefix: Type.String({ minLength: 1 }),
    llmConfigLabel: Type.String({ minLength: 1 }),
  }),
  server: Type.Object({
    port: Type.Integer({ minimum: 1 }),
    /** 监听地址：0.0.0.0 允许局域网 IP 访问 */
    host: Type.Optional(Type.String({ minLength: 1 })),
    /** 开发 Vite 源站与一体部署同源地址均可列入 */
    corsOrigin: Type.Union([
      Type.String({ minLength: 1 }),
      Type.Array(Type.String({ minLength: 1 }), { minItems: 1 }),
    ]),
  }),
  timeouts: Type.Object({
    bizApiMs: Type.Integer({ minimum: 1000 }),
    modelMs: Type.Integer({ minimum: 1000 }),
    agentMs: Type.Integer({ minimum: 1000 }),
  }),
  agent: Type.Object({
    maxToolRoundtrips: Type.Integer({ minimum: 1 }),
  }),
});

export type AppConfig = Static<typeof AppConfigSchema>;

export function resolveConfigPath(): string {
  const here = dirname(fileURLToPath(import.meta.url));
  return resolve(here, "../../../config/app.config.json");
}

export function loadAppConfig(): AppConfig {
  const raw = JSON.parse(readFileSync(resolveConfigPath(), "utf8")) as unknown;
  if (!Value.Check(AppConfigSchema, raw)) {
    const errors = [...Value.Errors(AppConfigSchema, raw)].map(
      (e) => `${e.path}: ${e.message}`,
    );
    throw new Error(`Invalid app.config.json:\n${errors.join("\n")}`);
  }
  // rootPath 统一为 "" 或 "/prefix"（无尾部斜杠）
  const trimmed = raw.rootPath?.trim() ?? "";
  return {
    ...raw,
    rootPath: trimmed ? `/${trimmed.replace(/^\/+|\/+$/g, "")}` : "",
  };
}

export function bizOpsUrl(config: AppConfig, path: string): string {
  const base = config.bizOps.baseUrl.replace(/\/$/, "");
  const prefix = config.bizOps.apiPrefix.startsWith("/")
    ? config.bizOps.apiPrefix
    : `/${config.bizOps.apiPrefix}`;
  const p = path.startsWith("/") ? path : `/${path}`;
  return `${base}${prefix}${p}`;
}
