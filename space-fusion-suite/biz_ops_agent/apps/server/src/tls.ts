import { readFileSync } from "node:fs";
import { dirname, isAbsolute, resolve } from "node:path";
import { getCACertificates, setDefaultCACertificates } from "node:tls";
import { resolveConfigPath, type AppConfig } from "./config.js";

/**
 * 出站 HTTPS 的证书信任配置。
 *
 * 典型故障：服务端只下发叶子证书、缺少中间 CA 时，Node 报
 * `unable to verify the first certificate`（UNABLE_TO_VERIFY_LEAF_SIGNATURE）。
 * 根治办法是让服务端补全证书链；无法立即修复时，用 `tls.caFile` 显式信任缺失的中间证书
 * （该中间证书须能链到已在信任库中的根证书）。
 */
function resolveCaFile(config: AppConfig): string | null {
  const caFile = config.tls?.caFile?.trim();
  if (!caFile) return null;
  return isAbsolute(caFile)
    ? caFile
    : resolve(dirname(resolveConfigPath()), caFile);
}

/**
 * 应用证书信任配置（进程级，覆盖 axios 与 fetch 等所有出站 HTTPS）。
 *
 * - `caFile`：把该 PEM 追加到 Node 默认信任库，其余证书仍按默认规则校验；
 * - `insecureSkipVerify`：跳过校验（仅限测试环境）。
 *
 * 必须在任何出站请求之前调用（影响后续新建的 TLS 连接）。
 */
export function applyTlsTrust(config: AppConfig): void {
  const caFile = resolveCaFile(config);
  if (caFile) {
    const pem = readFileSync(caFile, "utf8");
    setDefaultCACertificates([...getCACertificates("default"), pem]);
    console.log(`[tls] 已追加信任 CA：${caFile}`);
  }
  if (config.tls?.insecureSkipVerify) {
    process.env.NODE_TLS_REJECT_UNAUTHORIZED = "0";
    console.warn(
      "[tls] 警告：已跳过证书校验（tls.insecureSkipVerify），仅可用于测试环境",
    );
  }
}
