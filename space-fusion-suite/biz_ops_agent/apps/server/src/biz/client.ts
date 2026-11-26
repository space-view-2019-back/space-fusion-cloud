import axios, {
  type AxiosInstance,
  type AxiosRequestConfig,
  type AxiosResponse,
} from "axios";
import type { AppConfig } from "../config.js";
import { bizOpsUrl } from "../config.js";

export type CommonResponse<T> = {
  status: boolean;
  code: string;
  msg: string;
  info: T;
};

/** 日志中出现的敏感请求头一律脱敏，绝不落盘真实 token。 */
const SENSITIVE_HEADERS: Record<string, true> = {
  authorization: true,
  cookie: true,
  "x-api-key": true,
};

/** 脱敏展示：保留首尾少量字符，便于定位是哪个 token，不泄露完整值。 */
export function maskSecret(value: string): string {
  if (value.length <= 8) return "***";
  return `${value.slice(0, 4)}…${value.slice(-4)} (len=${value.length})`;
}

function headerRecord(
  headers: AxiosRequestConfig["headers"] | undefined,
): Record<string, string> {
  if (!headers) return {};
  const out: Record<string, string> = {};
  const collect = (entries: Record<string, unknown>) => {
    for (const [k, v] of Object.entries(entries)) {
      if (v == null) continue;
      const raw = Array.isArray(v) ? v.join(", ") : String(v);
      out[k] = SENSITIVE_HEADERS[k.toLowerCase()]
        ? maskSecret(raw)
        : raw;
    }
  };
  // AxiosHeaders 走 toJSON()，普通对象直接枚举；用 in 收窄避免断言取成员。
  if (typeof headers === "object" && "toJSON" in headers) {
    const toJSON = headers.toJSON;
    if (typeof toJSON === "function") {
      collect(toJSON.call(headers) as Record<string, unknown>);
      return out;
    }
  }
  collect(headers as Record<string, unknown>);
  return out;
}

function logBizRequest(
  method: string,
  url: string,
  config: AxiosRequestConfig,
): void {
  console.log(
    "[biz-request]",
    JSON.stringify({
      method,
      url,
      headers: headerRecord(config.headers),
      params: config.params ?? null,
      data: config.data ?? null,
    }),
  );
}

/** 响应体里的敏感字段名（模型配置接口会返回 apiKey）。 */
const SENSITIVE_BODY_FIELDS: Record<string, true> = {
  apiKey: true,
  apikey: true,
  api_key: true,
  password: true,
  secret: true,
  token: true,
};

/** 把响应体里的敏感字段替换为掩码，避免 apiKey 之类的密钥进日志。 */
function redactSecrets(value: unknown, depth = 0): unknown {
  if (depth > 6) return value;
  if (Array.isArray(value)) {
    return value.map((item) => redactSecrets(item, depth + 1));
  }
  if (value && typeof value === "object") {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(value as Record<string, unknown>)) {
      out[k] = SENSITIVE_BODY_FIELDS[k.toLowerCase()]
        ? "***"
        : redactSecrets(v, depth + 1);
    }
    return out;
  }
  return value;
}

/** 字符串响应体里也可能藏着密钥（如大模型配置是 JSON 字符串），尽力脱敏。 */
function redactText(value: string): string {
  const trimmed = value.trim();
  if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
    return value.slice(0, 200);
  }
  try {
    const parsed: unknown = JSON.parse(trimmed);
    return JSON.stringify(redactSecrets(parsed)).slice(0, 200);
  } catch {
    return value.slice(0, 200);
  }
}

function logBizResponse(
  method: string,
  url: string,
  res: AxiosResponse<CommonResponse<unknown>>,
): void {
  console.log(
    "[biz-response]",
    JSON.stringify({
      method,
      url,
      httpStatus: res.status,
      status: res.data?.status,
      code: res.data?.code,
      msg: res.data?.msg,
      infoType: typeof res.data?.info,
      infoPreview:
        typeof res.data?.info === "string"
          ? redactText(res.data.info)
          : res.data?.info == null
            ? null
            : "[object]",
    }),
  );
}

/**
 * 业务 API 客户端。
 *
 * - 单例复用：axios 实例与拦截器只创建一次，避免每请求重建实例（分配与连接复用）。
 * - 鉴权按请求注入：token 走请求头，不落在实例闭包里，避免跨 token 串味。
 * - 日志脱敏：Authorization 等敏感头只打印掩码。
 */
let sharedClient: AxiosInstance | null = null;
let sharedTimeout = 0;

export function getBizClient(config: AppConfig): AxiosInstance {
  const timeout = config.timeouts.bizApiMs;
  if (sharedClient && sharedTimeout === timeout) return sharedClient;

  const client = axios.create({
    timeout,
    validateStatus: () => true,
  });

  client.interceptors.request.use((req) => {
    // 强制覆盖，避免默认头/代理改写导致鉴权丢失
    req.headers.set("Accept", "application/json");
    // 无 body 的 POST 不带 Content-Type，避免部分网关误判
    if (req.data === undefined || req.data === null || req.data === "") {
      req.headers.delete("Content-Type");
    } else if (!req.headers.get("Content-Type")) {
      req.headers.set("Content-Type", "application/json");
    }

    const url = axios.getUri(req);
    logBizRequest(String(req.method ?? "POST").toUpperCase(), url, req);
    return req;
  });

  client.interceptors.response.use((res) => {
    const url = axios.getUri(res.config);
    logBizResponse(
      String(res.config.method ?? "POST").toUpperCase(),
      url,
      res as AxiosResponse<CommonResponse<unknown>>,
    );
    return res;
  });

  sharedClient = client;
  sharedTimeout = timeout;
  return client;
}

function authHeaders(token: string): Record<string, string> {
  return { Authorization: token };
}

export async function postBizJson<T>(
  config: AppConfig,
  token: string,
  path: string,
  body?: unknown,
): Promise<CommonResponse<T>> {
  const client = getBizClient(config);
  const url = bizOpsUrl(config, path);
  const res = await client.post<CommonResponse<T>>(
    url,
    body === undefined ? null : body,
    { headers: authHeaders(token) },
  );
  return res.data;
}

export async function postBizQuery<T>(
  config: AppConfig,
  token: string,
  path: string,
  query: Record<string, string>,
): Promise<CommonResponse<T>> {
  const client = getBizClient(config);
  const url = bizOpsUrl(config, path);
  const res = await client.post<CommonResponse<T>>(url, null, {
    params: query,
    headers: authHeaders(token),
  });
  return res.data;
}
