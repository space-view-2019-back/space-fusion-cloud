// jsencrypt 的 CommonJS 入口 (bin/jsencrypt.min.js) 直接导出构造函数本身,
// 命名空间导入拿不到 JSEncrypt, 必须用默认导入
import JSEncrypt from "jsencrypt";
import { config } from "./config";

/**
 * 完全复刻 login‑online‑headers.html 中 fnencrypt 函数
 * 使用jsencrypt库，和浏览器jsencrypt.min.js行为完全一致
 */
export function rsaEncrypt(plainText: string): string {
  const enc = new JSEncrypt();
  enc.setPublicKey(config.publicKey);
  const encrypted = enc.encrypt(plainText);
  if (!encrypted) {
    throw new Error("RSA加密失败(JSEncrypt.encrypt返回空)");
  }
  return encrypted;
}
