import { Hono } from "hono";
import { streamSSE } from "hono/streaming";
import { Type, type Static } from "@sinclair/typebox";
import { Value } from "@sinclair/typebox/value";
import type { AppConfig } from "../config.js";
import { AgentService } from "../agent/agent-service.js";
import { CAPABILITY_INTRO, isChitchat } from "../agent/capability.js";
import { sessionStore } from "../agent/session-store.js";
import { clearSessionToolCache } from "../agent/tools/index.js";
import { fetchLlmConfig } from "../biz/llm-config.js";
import { maskSecret } from "../biz/client.js";
import type { SseEvent } from "../types/sse.js";

const StreamBodySchema = Type.Object({
  sessionId: Type.String({ minLength: 1 }),
  question: Type.String({ minLength: 1 }),
});

const SessionBodySchema = Type.Object({
  sessionId: Type.String({ minLength: 1 }),
});

type StreamBody = Static<typeof StreamBodySchema>;
type SessionBody = Static<typeof SessionBodySchema>;

/**
 * SSE 心跳间隔（毫秒）。
 * 需小于 nginx `proxy_read_timeout`（默认 60s），否则长耗时请求会被中间层掐断。
 */
const KEEPALIVE_INTERVAL_MS = 15_000;

function extractToken(authorization: string | undefined): string | null {
  if (!authorization) return null;
  const raw = authorization.trim();
  if (!raw) return null;
  if (/^bearer\s+/i.test(raw)) {
    return raw.replace(/^bearer\s+/i, "").trim() || null;
  }
  return raw;
}

export function createAgentRoutes(config: AppConfig): Hono {
  const app = new Hono();
  const agentService = new AgentService(config);

  /**
   * 进入界面时立即调用：用 token 拉取大模型配置。
   * 失败时统一返回「token 异常」（不向前端泄露密钥与内部细节）。
   */
  app.post("/bootstrap", async (c) => {
    const rawAuthorization = c.req.header("Authorization");
    const token = extractToken(rawAuthorization);

    console.log(
      "[bootstrap] inbound",
      JSON.stringify({
        authorizationLength: rawAuthorization?.length ?? 0,
        token: token ? maskSecret(token) : null,
        strippedBearer: Boolean(
          rawAuthorization && /^bearer\s+/i.test(rawAuthorization.trim()),
        ),
      }),
    );

    if (!token) {
      console.error("[bootstrap] missing Authorization header");
      return c.json({ ok: false, message: "token 异常" }, 401);
    }

    try {
      const llm = await fetchLlmConfig(config, token);
      console.log(
        "[bootstrap] ok",
        JSON.stringify({ model: llm.model, host: llm.host }),
      );
      return c.json({
        ok: true,
        model: llm.model,
      });
    } catch (err) {
      const detail = err instanceof Error ? err.message : String(err);
      console.error("[bootstrap] llm config failed:", detail);
      return c.json({ ok: false, message: "token 异常" }, 401);
    }
  });

  app.post("/stream", async (c) => {
    const token = extractToken(c.req.header("Authorization"));
    if (!token) {
      return c.json(
        { type: "error", message: "缺少 Authorization: <token>" },
        401,
      );
    }

    let body: unknown;
    try {
      body = await c.req.json();
    } catch {
      return c.json({ type: "error", message: "请求体必须是 JSON" }, 400);
    }

    if (!Value.Check(StreamBodySchema, body)) {
      return c.json(
        {
          type: "error",
          message: "入参须为 { sessionId: string, question: string }",
        },
        400,
      );
    }

    const { sessionId, question } = body as StreamBody;

    const res = streamSSE(c, async (stream) => {
      const ac = new AbortController();
      stream.onAbort(() => ac.abort());

      const write = async (event: SseEvent) => {
        if (stream.aborted) return;
        await stream.writeSSE({
          event: event.type,
          data: JSON.stringify(event),
        });
      };

      // 心跳：SSE 允许以 ':' 开头的注释行，浏览器与前端解析器都会忽略。
      // 模型思考或工具调用期间可能长时间没有任何事件，靠心跳避免 nginx 等
      // 中间层因读超时（proxy_read_timeout 默认 60s）断开长连接。
      const keepalive = setInterval(() => {
        if (stream.aborted) return;
        void stream.write(": ping\n\n");
      }, KEEPALIVE_INTERVAL_MS);

      try {
        // 无意义闲聊（"你好"、"111" 等）不调用模型与工具，直接回能力介绍。
        if (isChitchat(question)) {
          await write({ type: "text", content: CAPABILITY_INTRO });
          await write({ type: "done" });
          return;
        }
        await agentService.runStream(sessionId, question, token, {
          onEvent: write,
          signal: ac.signal,
        });
      } catch (err) {
        const message =
          err instanceof Error ? err.message : "Agent 执行失败";
        console.error("[agent] error:", message);
        await write({ type: "error", message });
      } finally {
        clearInterval(keepalive);
      }
    });

    // streamSSE 内部会把 Cache-Control 覆盖为 no-cache，且 hono 在响应返回时会把
    // context 上已设置的请求头合并回响应（覆盖同名项），因此必须在 streamSSE 之后
    // 再设置，才能最终生效：
    // - X-Accel-Buffering: no  → 告诉 nginx 不要缓冲响应，SSE 边到边下发
    // - no-transform            → 禁止中间代理（gzip 等）改写流内容
    c.header("Cache-Control", "no-cache, no-transform");
    c.header("X-Accel-Buffering", "no");
    res.headers.set("Cache-Control", "no-cache, no-transform");
    res.headers.set("X-Accel-Buffering", "no");
    return res;
  });

  /** 开启新会话前可调用：丢弃当前会话上下文（也可仅换新 sessionId）。 */
  app.post("/session/reset", async (c) => {
    const token = extractToken(c.req.header("Authorization"));
    if (!token) {
      return c.json({ ok: false, message: "缺少 Authorization: <token>" }, 401);
    }

    let body: unknown;
    try {
      body = await c.req.json();
    } catch {
      return c.json({ ok: false, message: "请求体必须是 JSON" }, 400);
    }

    if (!Value.Check(SessionBodySchema, body)) {
      return c.json(
        { ok: false, message: "入参须为 { sessionId: string }" },
        400,
      );
    }

    const { sessionId } = body as SessionBody;
    sessionStore.clear(token, sessionId);
    clearSessionToolCache(token, sessionId);
    return c.json({ ok: true });
  });

  return app;
}
