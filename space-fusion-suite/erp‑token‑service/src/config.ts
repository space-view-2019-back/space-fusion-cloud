import dotenv from "dotenv";
dotenv.config();

export const config = {
  serverPort: Number(process.env.SERVER_PORT || 3010),
  erpProxyBase: process.env.ERP_PROXY_BASE || "http://127.0.0.1:8880/api",
  innerToken: process.env.INNER_TOKEN!,
  erpAccount: process.env.ERP_ACCOUNT || "",
  erpPassword: process.env.ERP_PASSWORD || "",
  cacheTtlMs: Number(process.env.CACHE_TTL_MS || 1800000),
  publicKey: `-----BEGIN PUBLIC KEY-----
MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQC2UXQ/poIsw/lTm+sVX9nB4vxO
R7LuKej9qBCSi8365WSwxu4UuQzHc8VHNB1A+J5laUj0QZalbNRHYoguKF4WmjlB
Y/mTGVXChjc89exQ4DmSklEOEsUNi1q4tOoJvBRjTtzO/vbzPJEx6Yr+2+GAlk7m
NlOPasNJzvPAsZ4zqQIDAQAB
-----END PUBLIC KEY-----`,
};
