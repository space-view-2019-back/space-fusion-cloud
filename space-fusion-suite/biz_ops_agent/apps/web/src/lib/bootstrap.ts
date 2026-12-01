import { apiUrl } from "./root-path";

export type BootstrapOk = { ok: true; model: string };
export type BootstrapFail = { ok: false; message: string };
export type BootstrapResult = BootstrapOk | BootstrapFail;

/**
 * 进入界面立即拉取大模型配置；失败时前端统一展示「token 异常」。
 */
export async function bootstrapAgent(
  token: string,
  signal?: AbortSignal,
): Promise<BootstrapResult> {
  console.info("[bootstrap] send Authorization length=", token.length);
  const res = await fetch(apiUrl("/api/agent/bootstrap"), {
    method: "POST",
    headers: {
      Authorization: token,
    },
    signal,
  });

  const data = (await res.json().catch(() => null)) as
    | { ok?: boolean; model?: string; message?: string }
    | null;

  if (!res.ok || !data?.ok || !data.model) {
    return { ok: false, message: "token 异常" };
  }

  return { ok: true, model: data.model };
}
