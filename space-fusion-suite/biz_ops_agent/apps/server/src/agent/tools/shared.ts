import type { AgentToolResult } from "@earendil-works/pi-agent-core";
import type { AppConfig } from "../../config.js";
import type { CommonResponse } from "../../biz/client.js";

export type ToolContext = {
  config: AppConfig;
  token: string;
  sessionId: string;
  cache: SessionToolCache;
};

export type PageInfo<T> = {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
};

const JUNK_KEYS = new Set([
  "add",
  "opaque",
  "acquire",
  "andIncrement",
  "andDecrement",
  "plain",
]);

export function toolText(payload: unknown): AgentToolResult {
  return {
    content: [
      {
        type: "text",
        // 紧凑 JSON：缩进会让工具结果体积近乎翻倍，
        // 而模型解析 JSON 不需要可读缩进，token 成本却按体积计。
        text: typeof payload === "string" ? payload : JSON.stringify(payload),
      },
    ],
    details: {},
  };
}

export function toolError(message: string): AgentToolResult {
  return {
    content: [{ type: "text", text: JSON.stringify({ ok: false, error: message }) }],
    details: {},
    isError: true,
  };
}

export function assertBizOk<T>(
  res: CommonResponse<T> | undefined,
  apiPath: string,
): T {
  if (!res) {
    throw new Error(`${apiPath} 无响应`);
  }
  if (res.status !== true || String(res.code) !== "200") {
    const code = res.code ?? "n/a";
    const msg = res.msg || "业务调用失败";
    if (code === "20011") throw new Error(`${apiPath} 未授权：${msg}`);
    if (code === "90003") throw new Error(`${apiPath} 参数校验失败：${msg}`);
    if (code === "503") throw new Error(`${apiPath} 服务不可用：${msg}`);
    throw new Error(`${apiPath} 失败：${msg} (code=${code})`);
  }
  if (res.info === null || res.info === undefined) {
    throw new Error(`${apiPath} 成功但 info 为空，不能视为查无数据`);
  }
  return res.info;
}

export function cleanJson<T>(value: T): T {
  return cleanValue(value) as T;
}

function cleanValue(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(cleanValue);
  if (value && typeof value === "object") {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(value as Record<string, unknown>)) {
      if (JUNK_KEYS.has(k)) continue;
      out[k] = cleanValue(v);
    }
    return out;
  }
  return value;
}

export function todayYmd(base = new Date()): string {
  const y = base.getFullYear();
  const m = String(base.getMonth() + 1).padStart(2, "0");
  const d = String(base.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function daysBetween(earlierYmd: string, laterYmd: string): number {
  const a = Date.parse(`${earlierYmd}T00:00:00`);
  const b = Date.parse(`${laterYmd}T00:00:00`);
  if (Number.isNaN(a) || Number.isNaN(b)) return 0;
  return Math.floor((b - a) / 86400000);
}

export function formatFileSize(bytes: unknown): string {
  const n = Number(bytes);
  if (!Number.isFinite(n) || n < 0) return "未知";
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
  return `${(n / (1024 * 1024)).toFixed(2)} MB`;
}

/**
 * 工具返回给模型的行数上限。
 *
 * 业务全量数据可达数千行；整包塞进模型上下文会挤爆窗口，
 * 且模型只需统计口径与代表性样本。统计类字段一律基于全量计算，
 * 只有明细行做截断，并显式告知模型已截断。
 */
export const MAX_TOOL_ROWS = 50;

/** 明细行截断结果：模型据此判断是否可以据此回答「全部」。 */
export type CappedRows<T> = {
  rows: T[];
  /** 全量行数（未截断） */
  totalCount: number;
  /** 实际返回行数 */
  returnedCount: number;
  truncated: boolean;
};

/** 截断明细行；统计口径不受影响。 */
export function capRows<T>(rows: T[], limit = MAX_TOOL_ROWS): CappedRows<T> {
  const totalCount = rows.length;
  if (totalCount <= limit) {
    return { rows, totalCount, returnedCount: totalCount, truncated: false };
  }
  return {
    rows: rows.slice(0, limit),
    totalCount,
    returnedCount: limit,
    truncated: true,
  };
}

/** 逾期节点的一行（合同 → 标的 → 节点 归属完整）。 */
export type OverdueNodeRow = {
  contractId: unknown;
  contractNumber: unknown;
  contractName: unknown;
  counterpartyUnit: unknown;
  contractNature: unknown;
  contractNatureLabel: string;
  contractHandlerId: unknown;
  subjectContent: unknown;
  projectId: unknown;
  projectName: unknown;
  nodeId: unknown;
  nodeName: unknown;
  plannedDate: string;
  taxNodeAmount: number;
  taxValidNodeAmount: unknown;
  nodeStatus: unknown;
  nodeStatusLabel: string;
  overdueDays: number;
};

/**
 * 一次 D1 巡检的完整结果（未截断）。
 *
 * detect_overdue_nodes 出于上下文考虑只返回前 N 行明细，
 * 但报告必须覆盖全部逾期节点；因此完整结果留在会话缓存里，
 * 由 render_report 直接读取，避免让模型把上千行原样回传。
 */
export type DetectionResult = {
  overdue: OverdueNodeRow[];
  missingPlanDate: OverdueNodeRow[];
  scanned: { contracts: number; subjects: number; nodes: number };
  baseDate: string;
  fetchedAt: string;
  truncated: boolean;
  /** 本次巡检的过滤范围（全量或具体条件），用于报告口径标注。 */
  scope: string;
};

/**
 * 会话级缓存。
 *
 * 只缓存「无过滤条件的全量合同集合」：D1 巡检与 E2 报告的唯一全量数据源。
 * 带过滤条件的检索结果绝不能写入这里，否则复用时会漏掉范围外的合同，
 * 导致巡检结论错误。
 */
export class SessionToolCache {
  contracts: unknown[] | null = null;
  contractsFetchedAt: string | null = null;
  detection: DetectionResult | null = null;

  /** 写入全量合同集合（必须来自无过滤条件的翻页结果）。 */
  setContracts(records: unknown[], fetchedAt?: string): void {
    this.contracts = records;
    this.contractsFetchedAt = fetchedAt ?? new Date().toISOString();
    // 合同集合变了，旧的巡检结论作废
    this.detection = null;
  }

  /** 写入最近一次巡检的完整结果。 */
  setDetection(result: DetectionResult): void {
    this.detection = result;
  }
}

/** 会话级 cache：token+sessionId → 缓存 */
const cacheByKey = new Map<string, SessionToolCache>();

export function getSessionToolCache(
  token: string,
  sessionId: string,
): SessionToolCache {
  const key = `${token}::${sessionId}`;
  let cache = cacheByKey.get(key);
  if (!cache) {
    cache = new SessionToolCache();
    cacheByKey.set(key, cache);
  }
  return cache;
}

export function clearSessionToolCache(token: string, sessionId: string): void {
  cacheByKey.delete(`${token}::${sessionId}`);
}
