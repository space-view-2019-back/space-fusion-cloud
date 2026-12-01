/**
 * 部署根路径（子路径部署时的 URL 前缀）。
 *
 * 生产：后端在返回 index.html 时注入 window.__ROOT_PATH__（如 "/biz-ops-agent"）。
 * 本地：Vite dev server 直出 index.html，无注入，等价于 ""。
 */
export const ROOT_PATH = (() => {
  const injected =
    typeof window === "undefined" ? undefined : window.__ROOT_PATH__;
  const trimmed = (injected ?? "").trim().replace(/^\/+|\/+$/g, "");
  return trimmed ? `/${trimmed}` : "";
})();

/** 拼接 API 地址：本地为 /api/...，子路径部署为 /biz-ops-agent/api/... */
export function apiUrl(path: string): string {
  const suffix = path.startsWith("/") ? path : `/${path}`;
  return `${ROOT_PATH}${suffix}`;
}
