import { Agent, type AgentMessage } from "@earendil-works/pi-agent-core";
import {
  createModels,
  createProvider,
  type Model,
} from "@earendil-works/pi-ai";
import { anthropicMessagesApi } from "@earendil-works/pi-ai/api/anthropic-messages.lazy";
import type { AppConfig } from "../config.js";
import type { SseEvent } from "../types/sse.js";
import {
  fetchLlmConfig,
  normalizeModelBaseUrl,
} from "../biz/llm-config.js";
import { buildSystemPrompt, createBizOpsTools } from "./tools/index.js";
import { sessionStore } from "./session-store.js";

export type AgentStreamHandlers = {
  onEvent: (event: SseEvent) => void | Promise<void>;
  signal?: AbortSignal;
};

/**
 * AgentService：隔离 Pi Agent 原生 API。
 * 模型网关使用 Anthropic Messages 协议（/v1/messages）。
 */
export class AgentService {
  constructor(private readonly config: AppConfig) {}

  async runStream(
    sessionId: string,
    question: string,
    token: string,
    handlers: AgentStreamHandlers,
  ): Promise<void> {
    const session = sessionStore.open(token, sessionId);
    const priorMessages: AgentMessage[] = [...session.messages];

    const llm = await fetchLlmConfig(this.config, token);
    const baseUrl = normalizeModelBaseUrl(llm.host);
    const providerId = "biz-ops-llm";

    console.log(
      "[llm] resolved",
      JSON.stringify({
        protocol: "anthropic-messages",
        baseUrl,
        model: llm.model,
        endpoint: `${baseUrl}/v1/messages`,
      }),
    );

    const model: Model<"anthropic-messages"> = {
      id: llm.model,
      name: llm.model,
      api: "anthropic-messages",
      provider: providerId,
      baseUrl,
      // 业务问答不需要推理链：声明为 reasoning 模型后，pi-ai 会显式下发
      // thinking:{type:"disabled"}，让上游不要产出思考块。
      // 否则思考块会被 pi-ai 原样回放进下一轮请求，既拖慢又挤占上下文。
      reasoning: true,
      input: ["text"],
      cost: { input: 0, output: 0, cacheRead: 0, cacheWrite: 0 },
      contextWindow: 128000,
      maxTokens: 8192,
    };

    const provider = createProvider({
      id: providerId,
      name: "BizOps LLM",
      baseUrl,
      auth: {
        apiKey: {
          name: "BizOps LLM",
          resolve: async () => ({ auth: { apiKey: llm.apiKey } }),
        },
      },
      models: [model],
      api: anthropicMessagesApi(),
    });

    const models = createModels();
    models.setProvider(provider);

    const tools = createBizOpsTools({
      config: this.config,
      token,
      sessionId,
    });
    let toolRoundtrips = 0;
    let hitMaxToolRoundtrips = false;
    let blockedToolCalls = 0;
    const maxRoundtrips = this.config.agent.maxToolRoundtrips;

    const agent = new Agent({
      sessionId,
      initialState: {
        systemPrompt: buildSystemPrompt(),
        model,
        tools,
        messages: priorMessages,
      },
      streamFn: models.streamSimple.bind(models),
      beforeToolCall: async ({ toolCall }) => {
        const name = toolCall.name.toLowerCase();
        if (/(^|_)(save|delete|update|create|write)(_|$)/.test(name)) {
          return {
            block: true,
            reason: "高危写操作接口已默认拦截",
          };
        }
        // 轮次用尽：拦截后续工具调用，让模型基于已有数据收敛出最终答复，
        // 而不是直接结束回合导致前端只收到空的正文。
        if (hitMaxToolRoundtrips) {
          blockedToolCalls += 1;
          return {
            block: true,
            reason: `已达到本轮最大工具调用轮次（${maxRoundtrips}），请停止调用工具，直接基于已有数据给出最终答复。`,
          };
        }
        return undefined;
      },
      afterToolCall: async (ctx) => {
        if (ctx.isError) {
          return {
            content: [
              {
                type: "text",
                text: `工具调用失败：${JSON.stringify(ctx.result)}`,
              },
            ],
            isError: true,
          };
        }
        return undefined;
      },
      finishTurn: async (turn) => {
        if (
          turn.message.stopReason === "error" ||
          turn.message.stopReason === "aborted"
        ) {
          return { action: "end" as const };
        }
        // 收敛守卫必须放在轮次计数之前：轮次上限达成后本分支会提前 return，
        // 守卫若排在其后则永远不可达，模型无视拦截时会一直空转到超时。
        if (blockedToolCalls >= 2) {
          return { action: "end" as const };
        }
        if (turn.toolResults.length > 0) {
          toolRoundtrips += 1;
          if (toolRoundtrips >= maxRoundtrips) {
            hitMaxToolRoundtrips = true;
            console.warn(
              `[agent] hit maxToolRoundtrips=${maxRoundtrips}, stop follow-up turns`,
            );
            // 不结束回合：下一轮工具调用会被 beforeToolCall 拦截，
            // 模型据此收敛出最终答复。
            return undefined;
          }
        }
        return undefined;
      },
    });

    const onEvent = handlers.onEvent;
    const unsubscribe = agent.subscribe(async (event) => {
      if (event.type === "message_update") {
        if (event.assistantMessageEvent.type === "text_delta") {
          await onEvent({
            type: "text",
            content: event.assistantMessageEvent.delta,
          });
          return;
        }
        // 模型的思考过程不外泄，只转发最终正文
      }

      if (event.type === "tool_execution_start") {
        await onEvent({
          type: "toolCall",
          name: event.toolName,
          status: "start",
          toolCallId: event.toolCallId,
        });
        console.log(`[tool] start ${event.toolName} session=${sessionId}`);
        return;
      }

      if (event.type === "tool_execution_end") {
        await onEvent({
          type: "toolCall",
          name: event.toolName,
          status: "end",
          toolCallId: event.toolCallId,
        });
        console.log(`[tool] end ${event.toolName} session=${sessionId}`);
      }
    });

    const agentTimeout = AbortSignal.timeout(this.config.timeouts.agentMs);
    const signal = handlers.signal
      ? AbortSignal.any([handlers.signal, agentTimeout])
      : agentTimeout;

    const onAbort = () => agent.abort();
    signal.addEventListener("abort", onAbort, { once: true });
    if (signal.aborted) agent.abort();

    try {
      await agent.prompt(question);
      if (signal.aborted) {
        throw new Error("本轮请求已取消或超时");
      }
      if (agent.state.errorMessage) {
        console.error("[llm] agent error:", agent.state.errorMessage);
        throw new Error(agent.state.errorMessage);
      }
      sessionStore.saveMessages(token, sessionId, [...agent.state.messages]);
      if (hitMaxToolRoundtrips) {
        await onEvent({
          type: "limitReached",
          maxToolRoundtrips: maxRoundtrips,
          message: `本次提问的工具调用轮次已达上限（${maxRoundtrips} 轮），以上答复基于已获取的数据。`,
        });
      }
      await onEvent({ type: "done" });
    } finally {
      signal.removeEventListener("abort", onAbort);
      unsubscribe();
      agent.reset();
    }
  }
}
