import type { AgentMessage } from "@earendil-works/pi-agent-core";
import { clearSessionToolCache } from "./tools/index.js";

export type SessionRecord = {
  sessionId: string;
  messages: AgentMessage[];
  updatedAt: number;
};

/**
 * 会话历史保留的最近轮次（用户提问 → 助手答复 为一轮）。
 * 超出部分丢弃，避免长会话把上下文撑爆、每轮都重发全部历史。
 */
const MAX_TURNS = 6;

/**
 * 工具结果正文的保留上限（字符）。
 *
 * 工具结果（尤其全量合同树）体量极大，多轮累积会把上下文撑破。
 * 最近一轮保留全文（后续追问常常要引用其中的数据），
 * 更早的结果按级截断——那些数据随时可以用工具重新拉。
 */
const TOOL_TEXT_LIMIT = 2000;

/**
 * 剥离助手消息里的思考块。
 *
 * 思考块属于模型的内部推理：既不该给用户看，也不该在后续轮次回放给模型
 * （会让上下文持续膨胀，并可能让模型把自己的推理当成既有结论）。
 */
function stripThinking(messages: AgentMessage[]): AgentMessage[] {
  return messages.map((message) => {
    if (message.role !== "assistant") return message;
    const content = message.content;
    if (!Array.isArray(content)) return message;
    if (!content.some((block) => block.type === "thinking")) return message;
    return {
      ...message,
      content: content.filter((block) => block.type !== "thinking"),
    };
  });
}

/**
 * 丢弃历史里的系统消息。
 *
 * 系统消息由 pi 在每轮根据「当前系统提示 + 当前工具列表」生成；
 * 若把上一轮的系统消息持久化再回放，它会顶替新生成的那份，
 * 导致提示词与工具声明被冻结在首次会话的状态。持久化时剔除即可，
 * Agent 会在下一轮重建。
 */
function dropSystemMessages(messages: AgentMessage[]): AgentMessage[] {
  return messages.filter((message) => message.role !== "system");
}

/**
 * 按「距今多少轮」给工具结果分级截断。
 *
 * - 最近一轮：全文（后续追问常常直接引用这批数据）；
 * - 倒数第二轮：留 TOOL_TEXT_LIMIT 的摘要；
 * - 更早：只留 TOOL_TEXT_LIMIT/4 的开头。
 *
 * 分级而非一刀切：既保住「刚才那批」的可引用性，
 * 又不让多轮累积把上下文窗口撑爆。
 */
function trimToolResults(messages: AgentMessage[]): AgentMessage[] {
  const userIndexes: number[] = [];
  messages.forEach((message, index) => {
    if (message.role === "user") userIndexes.push(index);
  });
  if (userIndexes.length === 0) return messages;

  // 每个工具结果属于它之前最近的那一轮提问
  const roundOfIndex = (index: number): number => {
    let round = -1;
    for (let i = 0; i < userIndexes.length; i += 1) {
      if (userIndexes[i] <= index) round = i;
    }
    return round;
  };
  const newestRound = userIndexes.length - 1;

  return messages.map((message, index) => {
    if (message.role !== "toolResult") return message;
    const age = newestRound - roundOfIndex(index);
    if (age <= 0) return message;

    const limit =
      age === 1 ? TOOL_TEXT_LIMIT : Math.floor(TOOL_TEXT_LIMIT / 4);
    const content = message.content;
    if (!Array.isArray(content)) return message;
    let changed = false;
    const trimmed = content.map((block) => {
      if (block.type !== "text" || block.text.length <= limit) {
        return block;
      }
      changed = true;
      return {
        ...block,
        text: `${block.text.slice(0, limit)}\n…（历史工具结果已截断，如需完整数据请重新调用工具）`,
      };
    });
    return changed ? { ...message, content: trimmed } : message;
  });
}

/**
 * 只保留最近若干轮对话。
 *
 * 切分点必须落在「用户提问」之前：一次工具调用与其结果要留在同一轮里，
 * 否则 pi-ai 只能补一条合成结果，等于丢掉了真实数据。
 */
function trimTurns(messages: AgentMessage[]): AgentMessage[] {
  const userIndexes: number[] = [];
  messages.forEach((message, index) => {
    if (message.role === "user") userIndexes.push(index);
  });

  if (userIndexes.length <= MAX_TURNS) return messages;

  const keepFrom = userIndexes[userIndexes.length - MAX_TURNS];
  return messages.slice(keepFrom);
}

/**
 * 进程内会话存储：每个 token 只保留「最新一条会话」。
 * 新 sessionId 到来时丢弃旧会话；无 DB / Redis。
 */
export class SessionStore {
  private readonly byToken = new Map<string, SessionRecord>();

  /**
   * 取得当前会话；若 sessionId 与已存不同，视为新会话并清空上下文。
   */
  open(token: string, sessionId: string): SessionRecord {
    const existing = this.byToken.get(token);
    if (existing && existing.sessionId === sessionId) {
      existing.updatedAt = Date.now();
      return existing;
    }

    if (existing) {
      clearSessionToolCache(token, existing.sessionId);
    }

    const record: SessionRecord = {
      sessionId,
      messages: [],
      updatedAt: Date.now(),
    };
    this.byToken.set(token, record);
    console.log(
      `[session] ${existing ? "replace" : "create"} sessionId=${sessionId}`,
    );
    return record;
  }

  saveMessages(token: string, sessionId: string, messages: AgentMessage[]): void {
    const existing = this.byToken.get(token);
    if (!existing || existing.sessionId !== sessionId) return;
    existing.messages = trimTurns(
      trimToolResults(stripThinking(dropSystemMessages(messages))),
    );
    existing.updatedAt = Date.now();
  }

  /** 显式结束当前会话（可选）。 */
  clear(token: string, sessionId?: string): void {
    const existing = this.byToken.get(token);
    if (!existing) return;
    if (sessionId && existing.sessionId !== sessionId) return;
    this.byToken.delete(token);
  }
}

export const sessionStore = new SessionStore();
