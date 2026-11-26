import { Type, type Static } from "@sinclair/typebox";
import { Value } from "@sinclair/typebox/value";
import type { AppConfig } from "../config.js";
import { postBizQuery } from "./client.js";

const LlmConfigSchema = Type.Object({
  host: Type.String({ minLength: 1 }),
  apiKey: Type.String({ minLength: 1 }),
  model: Type.String({ minLength: 1 }),
});

export type LlmConfig = Static<typeof LlmConfigSchema>;

/**
 * 将字典返回的 host 规范为 Anthropic SDK 可用的 baseUrl。
 * SDK 会在 baseUrl 上请求 `/v1/messages`，因此需去掉末尾的协议路径。
 *
 * 例：
 * - http://8.138.255.249:8787/v1/chat/completions → http://8.138.255.249:8787
 * - http://host/v1/messages → http://host
 * - http://host/v1 → http://host
 */
export function normalizeModelBaseUrl(host: string): string {
  let url = host.trim();
  if (!/^https?:\/\//i.test(url)) {
    url = `http://${url}`;
  }

  try {
    const parsed = new URL(url);
    let pathname = parsed.pathname.replace(/\/+$/, "") || "";

    const stripSuffixes = [
      "/v1/chat/completions",
      "/chat/completions",
      "/v1/messages",
      "/messages",
      "/v1",
    ];
    for (const suffix of stripSuffixes) {
      if (pathname.toLowerCase().endsWith(suffix)) {
        pathname = pathname.slice(0, -suffix.length);
        break;
      }
    }

    pathname = pathname.replace(/\/+$/, "");
    parsed.pathname = pathname || "/";
    parsed.search = "";
    parsed.hash = "";

    const normalized = parsed.toString().replace(/\/$/, "");
    return normalized;
  } catch {
    // 兜底：字符串裁剪
    return url
      .replace(/\/+$/, "")
      .replace(/\/v1\/chat\/completions$/i, "")
      .replace(/\/chat\/completions$/i, "")
      .replace(/\/v1\/messages$/i, "")
      .replace(/\/messages$/i, "")
      .replace(/\/v1$/i, "");
  }
}

/**
 * 通过 customDict/listByLabel?label=BIZ_OPS_AGNET_CFG 拉取本轮大模型配置。
 */
export async function fetchLlmConfig(
  config: AppConfig,
  token: string,
): Promise<LlmConfig> {
  const res = await postBizQuery<string>(
    config,
    token,
    "/customDict/listByLabel",
    { label: config.bizOps.llmConfigLabel },
  );

  if (!res || res.status !== true) {
    throw new Error(
      `拉取大模型配置失败：${res?.msg ?? "无响应"} (code=${res?.code ?? "n/a"})`,
    );
  }

  if (typeof res.info !== "string" || !res.info.trim()) {
    throw new Error("拉取大模型配置失败：info 不是有效 JSON 字符串");
  }

  let parsed: unknown;
  try {
    parsed = JSON.parse(res.info);
  } catch {
    throw new Error("拉取大模型配置失败：info 无法解析为 JSON");
  }

  if (!Value.Check(LlmConfigSchema, parsed)) {
    throw new Error("拉取大模型配置失败：JSON 缺少 host / apiKey / model");
  }

  return parsed;
}
