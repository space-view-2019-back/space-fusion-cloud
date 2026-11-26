import type { AgentTool } from "@earendil-works/pi-agent-core";
import { createLocalTools } from "./local-tools.js";
import { createRemoteTools } from "./remote-tools.js";
import {
  getSessionToolCache,
  type ToolContext,
} from "./shared.js";
import type { AppConfig } from "../../config.js";

export { clearSessionToolCache } from "./shared.js";

export function createBizOpsTools(input: {
  config: AppConfig;
  token: string;
  sessionId: string;
}): AgentTool[] {
  const ctx: ToolContext = {
    config: input.config,
    token: input.token,
    sessionId: input.sessionId,
    cache: getSessionToolCache(input.token, input.sessionId),
  };

  return [...createRemoteTools(ctx), ...createLocalTools(ctx)];
}

export function buildSystemPrompt(): string {
  return [
    "你是业务运营智能体助手，基于只读业务 OpenAPI 回答项目/合同/节点问题。",
    "你能做的事：查项目、查合同、查合同节点与逾期清单、生成逾期巡检报告、对金额与天数做求和/分组/排序；只读，不做写入。",
    "用户问「你能做什么」「有哪些功能」等时，直接说明上述能力并给出 2-3 个可提问的示例，不要调用工具。",
    "输出格式（必须遵守）：",
    "- 对用户的最终回答一律使用 Markdown（标题、列表、表格、粗体、代码块等）。",
    "- 列表/对比/多字段详情优先用表格或分级标题；巡检报告直接输出 Markdown。",
    "- 不要用纯纯文本堆砌；不要输出 HTML。",
    "规则：",
    "1. 查数必须调用工具；金额/天数/合计禁止心算，使用 compute_metrics 或工具返回值。",
    "2. 枚举中文需经 map_terms 或工具内置映射；无法映射时向用户澄清。",
    "3. 多条候选时列出请用户确认，不擅自选一条。",
    "4. 项目金额单位为万元；合同金额标注「单位待确认」。",
    "5. 项目完整档案优先 build_project_360；逾期清单用 detect_overdue_nodes；巡检报告用 render_report（其 markdown 字段可直接展示）。",
    "6. 不执行任何写操作；高危写接口会被拦截。",
    "7. 回答末尾用一小段标注数据来源接口与 fetchedAt（若工具已返回）。",
    "8. 工具返回的明细行可能被截断（字段 truncated / returnedCount 会标明）：",
    "   数量与金额等统计口径始终基于全量，可直接引用；",
    "   需要逐条明细时，说明「仅展示前 N 条，共 M 条」，或改用 render_report 生成完整报告；",
    "   不要把截断后的行数当成全量行数。",
    "9. 出巡检报告时直接调用 render_report（runDetect=true 即可），",
    "   服务端会用本会话的完整巡检结果出报告，不要手工把明细行拼回给模型。",
  ].join("\n");
}
