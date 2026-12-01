import { useEffect, useMemo, useRef, useState } from "react";
import { MarkdownView } from "./components/MarkdownView";
import { resetSession, streamAgent, type StreamEvent } from "./lib/agent-stream";
import { bootstrapAgent } from "./lib/bootstrap";
import { createSessionId } from "./lib/session";
import { readTokenFromUrl } from "./lib/token";

type ChatTurn = {
  id: string;
  role: "user" | "assistant";
  content: string;
  logs?: string[];
  error?: string;
};

type ReadyState =
  | { status: "loading" }
  | { status: "error"; message: string }
  | { status: "ready"; model: string };

export function App() {
  const token = useMemo(() => readTokenFromUrl(), []);
  const [ready, setReady] = useState<ReadyState>({ status: "loading" });
  const [sessionId, setSessionId] = useState(() => createSessionId());
  const [question, setQuestion] = useState("");
  const [turns, setTurns] = useState<ChatTurn[]>([]);
  const [running, setRunning] = useState(false);
  const [streamingTurnId, setStreamingTurnId] = useState<string | null>(null);
  const abortRef = useRef<AbortController | null>(null);
  const assistantIdRef = useRef<string | null>(null);
  const threadRef = useRef<HTMLDivElement | null>(null);
  const inputRef = useRef<HTMLTextAreaElement | null>(null);
  // 流式增量先缓冲再按帧提交，避免逐 token 重渲染
  const pendingTextRef = useRef("");
  const flushHandleRef = useRef<number | null>(null);

  useEffect(() => {
    const ac = new AbortController();

    async function runBootstrap() {
      if (!token) {
        setReady({ status: "error", message: "token 异常" });
        return;
      }

      setReady({ status: "loading" });
      try {
        const result = await bootstrapAgent(token, ac.signal);
        if (ac.signal.aborted) return;
        if (!result.ok) {
          setReady({ status: "error", message: "token 异常" });
          return;
        }
        setReady({ status: "ready", model: result.model });
      } catch (err) {
        if ((err as Error).name === "AbortError" || ac.signal.aborted) return;
        setReady({ status: "error", message: "token 异常" });
      }
    }

    void runBootstrap();
    return () => {
      ac.abort();
    };
  }, [token]);

  useEffect(() => {
    const el = threadRef.current;
    if (!el) return;
    el.scrollTop = el.scrollHeight;
  }, [turns, running, ready.status]);

  useEffect(() => {
    if (ready.status === "ready") {
      inputRef.current?.focus();
    }
  }, [ready.status]);

  const onCancel = () => {
    abortRef.current?.abort();
    abortRef.current = null;
    flushAssistantText();
    if (flushHandleRef.current !== null) {
      cancelAnimationFrame(flushHandleRef.current);
      flushHandleRef.current = null;
    }
    setRunning(false);
    setStreamingTurnId(null);
  };

  const onNewSession = async () => {
    if (ready.status !== "ready" || !token) return;
    if (running) onCancel();
    const oldId = sessionId;
    setSessionId(createSessionId());
    setTurns([]);
    setQuestion("");
    setRunning(false);
    setStreamingTurnId(null);
    assistantIdRef.current = null;
    // 丢弃旧会话残留的流式增量，避免串到新会话的首条消息
    pendingTextRef.current = "";
    try {
      await resetSession(oldId, token);
    } catch {
      // 本地已切换
    }
  };

  const patchAssistant = (patch: Partial<ChatTurn>) => {
    const id = assistantIdRef.current;
    if (!id) return;
    setTurns((prev) =>
      prev.map((t) => (t.id === id ? { ...t, ...patch } : t)),
    );
  };

  /** 把缓冲的流式增量一次性写进当前助手消息。 */
  const flushAssistantText = () => {
    const id = assistantIdRef.current;
    const pending = pendingTextRef.current;
    if (!id || !pending) return;
    pendingTextRef.current = "";
    setTurns((prev) =>
      prev.map((t) => (t.id === id ? { ...t, content: t.content + pending } : t)),
    );
  };

  const appendAssistantText = (delta: string) => {
    pendingTextRef.current += delta;
    if (flushHandleRef.current !== null) return;
    // 增量文本按帧合并：一帧只重渲染一次，
    // 避免每个 token 都触发整段 Markdown 的重新解析（长回答时是 O(n²)）。
    flushHandleRef.current = requestAnimationFrame(() => {
      flushHandleRef.current = null;
      flushAssistantText();
    });
  };

  const appendAssistantLog = (line: string) => {
    const id = assistantIdRef.current;
    if (!id) return;
    setTurns((prev) =>
      prev.map((t) =>
        t.id === id ? { ...t, logs: [...(t.logs ?? []), line] } : t,
      ),
    );
  };

  const onSend = async () => {
    if (
      ready.status !== "ready" ||
      !token ||
      !question.trim() ||
      running
    ) {
      return;
    }

    const userText = question.trim();
    const userTurn: ChatTurn = {
      id: createSessionId(),
      role: "user",
      content: userText,
    };
    const assistantTurn: ChatTurn = {
      id: createSessionId(),
      role: "assistant",
      content: "",
      logs: [],
    };
    assistantIdRef.current = assistantTurn.id;

    setTurns((prev) => [...prev, userTurn, assistantTurn]);
    setQuestion("");
    setRunning(true);
    setStreamingTurnId(assistantTurn.id);

    const ac = new AbortController();
    abortRef.current = ac;
    // 锁定本轮 session，避免发送后点「新会话」导致请求串会话
    const activeSessionId = sessionId;

    try {
      await streamAgent(activeSessionId, userText, token, {
        signal: ac.signal,
        onEvent: (event: StreamEvent) => {
          if (event.type === "text") {
            appendAssistantText(event.content);
            return;
          }
          if (event.type === "toolCall") {
            appendAssistantLog(
              `${event.status === "start" ? "调用" : "完成"} ${event.name}`,
            );
            return;
          }
          if (event.type === "error") {
            flushAssistantText();
            patchAssistant({ error: event.message });
            return;
          }
          if (event.type === "limitReached") {
            // 仅提示，不再阻断会话：服务端此时已给出基于已有数据的答复。
            appendAssistantLog(event.message);
          }
        },
      });
    } catch (err) {
      if ((err as Error).name === "AbortError") {
        patchAssistant({ error: "已取消" });
      } else {
        patchAssistant({
          error: err instanceof Error ? err.message : "请求失败",
        });
      }
    } finally {
      // 结束前把最后一批增量提交，避免尾部文字丢失
      flushAssistantText();
      if (flushHandleRef.current !== null) {
        cancelAnimationFrame(flushHandleRef.current);
        flushHandleRef.current = null;
      }
      setRunning(false);
      setStreamingTurnId(null);
      abortRef.current = null;
      assistantIdRef.current = null;
    }
  };

  if (ready.status === "loading") {
    return (
      <div className="cs-gate">
        <div className="cs-gate-card">
          <p>正在校验身份并加载模型配置…</p>
        </div>
      </div>
    );
  }

  if (ready.status === "error") {
    return (
      <div className="cs-gate">
        <div className="cs-gate-card error">
          <h1>token 异常</h1>
          <p>无法拉取大模型配置，请检查链接中的 token 是否有效后重试。</p>
        </div>
      </div>
    );
  }

  const canChat = ready.status === "ready";

  return (
    <div className="cs-shell">
      <div className="cs-widget" role="complementary" aria-label="业务助手客服窗口">
        <header className="cs-header">
          <div className="cs-header-main">
            <div className="cs-avatar" aria-hidden>
              助
            </div>
            <div>
              <p className="cs-title">业务运营助手</p>
              <p className="cs-status">
                <span className="cs-dot ok" />
                在线 · {ready.model}
              </p>
            </div>
          </div>
          <div className="cs-header-actions">
            {running ? (
              <button type="button" className="cs-icon-btn" onClick={onCancel}>
                停止
              </button>
            ) : null}
            <button
              type="button"
              className="cs-icon-btn"
              onClick={onNewSession}
              disabled={!canChat}
            >
              新会话
            </button>
          </div>
        </header>

        <div className="cs-body" ref={threadRef}>
          {turns.length === 0 ? (
            <div className="cs-empty">
              你好，我是业务运营助手，只读项目与合同数据，不做任何写入。
              <br />
              可以这样问我：
              <br />
              · 有哪些立项项目？
              <br />
              · 城东仓储这个项目的合同节点进展怎么样？
              <br />
              · 列出所有逾期未结算的合同节点
            </div>
          ) : (
            <div className="cs-turns">
              {turns.map((turn) => (
                <div
                  key={turn.id}
                  className={`cs-row ${turn.role === "user" ? "user" : "assistant"}`}
                >
                  <div
                    className={`cs-bubble ${turn.role === "assistant" ? "cs-bubble-md" : ""}`}
                  >
                    {turn.error ? (
                      <p className="cs-bubble-error">{turn.error}</p>
                    ) : null}
                    {turn.role === "assistant" ? (
                      turn.content ? (
                        <MarkdownView content={turn.content} />
                      ) : streamingTurnId === turn.id ? (
                        <p className="md-pending">正在输入…</p>
                      ) : null
                    ) : (
                      turn.content
                    )}
                    {turn.logs && turn.logs.length > 0 ? (
                      <div className="cs-logs">
                        {turn.logs.map((line, i) => (
                          <div key={`${turn.id}-log-${i}`}>{line}</div>
                        ))}
                      </div>
                    ) : null}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <footer className="cs-footer">
          <div className="cs-composer">
            <textarea
              ref={inputRef}
              value={question}
              rows={1}
              placeholder="请输入问题，Enter 发送"
              disabled={!canChat || running}
              onChange={(e) => setQuestion(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && !e.shiftKey) {
                  e.preventDefault();
                  void onSend();
                }
              }}
            />
            <button
              type="button"
              className="cs-send"
              onClick={onSend}
              disabled={!canChat || running || !question.trim()}
            >
              发送
            </button>
          </div>
          <div className="cs-hint">Shift+Enter 换行 · 仅保留当前会话</div>
        </footer>
      </div>
    </div>
  );
}
