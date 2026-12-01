import axios from "axios";
import { HttpCookieAgent, HttpsCookieAgent } from "http-cookie-agent/http";
import { CookieJar } from "tough-cookie";
import { config } from "./config";
import { rsaEncrypt } from "./rsaUtil";

interface LoginParam {
  account: string;
  password: string;
  rememberme?: string;
}

type CacheItem = {
  data: string;
  expireAt: number;
};
const cache = new Map<string, CacheItem>();

function extractLoginToken(html: string): string {
  // 页面形如: var login_token = '089b218ad777247853f3c3a76dc033b9';
  // 等号与引号之间的空格可有可无, 变量声明也可能被压缩或换行
  const m =
    html.match(/login_token\s*=\s*['"]([^'"]+)['"]/) ||
    html.match(/__token__\s*[:=]\s*['"]([^'"]+)['"]/) ||
    html.match(/name=["']__token__["']\s*value=["']([^'"]+)['"]/);
  if (!m) throw new Error("未能提取 login_token，登录页面格式变更");
  return m[1];
}

/**
 * 登录 ERP 并返回可直接使用的 Cookie 字符串
 */
export async function getErpCookie(params: LoginParam): Promise<string> {
  const { account, password, rememberme = "1" } = params;
  const cacheKey = account;

  const cached = cache.get(cacheKey);
  if (cached && Date.now() < cached.expireAt) {
    return cached.data;
  }

  const jar = new CookieJar();
  const httpAgent = new HttpCookieAgent({ cookies: { jar } });
  const httpsAgent = new HttpsCookieAgent({ cookies: { jar } });

  const http = axios.create({
    httpAgent,
    httpsAgent,
  });

  const pageRes = await http.get(config.erpProxyBase, {
    headers: { Accept: "text/html" },
  });
  const loginToken = extractLoginToken(pageRes.data);

  const encryptPayload = JSON.stringify({
    __token__: loginToken,
    account,
    password,
  });
  const iwk = rsaEncrypt(encryptPayload);

  const randomVal = Math.round(Math.random() * 1000);
  const loginUrl = `${config.erpProxyBase}/cloud/cms/r:${randomVal}`;

  const formData = new URLSearchParams();
  formData.set("iwk", iwk);
  formData.set("action", "login");
  formData.set("rememberme", rememberme);
  formData.set("iworkerid", "");

  const loginResp = await http.post(loginUrl, formData.toString(), {
    headers: {
      "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
      Accept: "application/json",
      "X-Requested-With": "XMLHttpRequest",
    },
  });

  const loginBody = loginResp.data;
  if (loginBody.error_code !== 0 && loginBody.error_code !== 2) {
    throw new Error(`登录业务失败: code=${loginBody.error_code}, msg=${loginBody.message}`);
  }

  const setCookies = loginResp.headers["set-cookie"] || [];
  const cookieStr = Array.isArray(setCookies)
    ? setCookies.map((c) => c.split(";")[0]).join("; ")
    : "";

  cache.set(cacheKey, {
    data: cookieStr,
    expireAt: Date.now() + config.cacheTtlMs,
  });

  return cookieStr;
}
