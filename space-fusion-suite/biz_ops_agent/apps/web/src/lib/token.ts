/**
 * 首页固定通过 ?token= 传入；仅内存使用，不持久化。
 * 使用 URLSearchParams 解码一次；避免二次 decode 破坏含 % 的 token。
 */
export function readTokenFromUrl(): string | null {
  const params = new URLSearchParams(window.location.search);
  const token = params.get("token")?.trim();
  if (!token) return null;
  // 去掉误加的引号：?token="xxx" / ?token='xxx'
  if (
    (token.startsWith('"') && token.endsWith('"')) ||
    (token.startsWith("'") && token.endsWith("'"))
  ) {
    return token.slice(1, -1).trim() || null;
  }
  return token;
}
