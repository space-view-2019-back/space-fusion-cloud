import { apiUrl } from "./root-path";

export type StreamEvent =
  | { type: "text"; content: string }
  | { type: "toolCall"; name: string; status: "start" | "end"; toolCallId?: string }
  | { type: "done" }
  | { type: "error"; message: string }
  | { type: "limitReached"; message: string; maxToolRoundtrips: number };

export type StreamHandlers = {
  onEvent: (event: StreamEvent) => void;
  signal?: AbortSignal;
};

function parseSseChunk(chunk: string): StreamEvent | null {
  const dataLine = chunk
    .split("\n")
    .map((l) => l.trimEnd())
    .find((l) => l.startsWith("data:"));
  if (!dataLine) return null;
  const raw = dataLine.replace(/^data:\s?/, "");
  try {
    return JSON.parse(raw) as StreamEvent;
  } catch {
    return null;
  }
}

function emitChunks(chunks: string[], onEvent: (event: StreamEvent) => void) {
  for (const chunk of chunks) {
    if (!chunk.trim()) continue;
    const event = parseSseChunk(chunk);
    if (event) onEvent(event);
  }
}

/**
 * Fetch + ReadableStream 解析 SSE；不引入任何 Agent SDK。
 */
export async function streamAgent(
  sessionId: string,
  question: string,
  token: string,
  handlers: StreamHandlers,
): Promise<void> {
  const res = await fetch(apiUrl("/api/agent/stream"), {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: token,
    },
    body: JSON.stringify({ sessionId, question }),
    signal: handlers.signal,
  });

  if (!res.ok || !res.body) {
    const text = await res.text().catch(() => "");
    try {
      const json = JSON.parse(text) as { message?: string };
      if (json.message) throw new Error(json.message);
    } catch (err) {
      if (err instanceof SyntaxError) {
        throw new Error(text || `请求失败 HTTP ${res.status}`);
      }
      throw err;
    }
    throw new Error(text || `请求失败 HTTP ${res.status}`);
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  while (true) {
    const { done, value } = await reader.read();
    if (done) {
      buffer += decoder.decode();
      // 连接结束时刷尾，避免最后一帧因缺少 \n\n 丢失（如 done/error）
      emitChunks(buffer.split("\n\n"), handlers.onEvent);
      break;
    }

    buffer += decoder.decode(value, { stream: true });
    const chunks = buffer.split("\n\n");
    buffer = chunks.pop() ?? "";
    emitChunks(chunks, handlers.onEvent);
  }
}

export async function resetSession(
  sessionId: string,
  token: string,
): Promise<void> {
  const res = await fetch(apiUrl("/api/agent/session/reset"), {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: token,
    },
    body: JSON.stringify({ sessionId }),
  });
  if (!res.ok) {
    throw new Error(`重置会话失败 HTTP ${res.status}`);
  }
}
