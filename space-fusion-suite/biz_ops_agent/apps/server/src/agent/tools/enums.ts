export type MapResult =
  | { ok: true; field: string; code: string; label: string }
  | { ok: false; field: string; input: string; hint: string };

/** code → 中文 */
const LABELS: Record<string, Record<string, string>> = {
  projectType: { "1": "开拓项目", "2": "立项项目" },
  businessType: { "1": "航天技术应用-民品" },
  projectTypeAttr: { "1": "其他", "2": "研发", "3": "技改" },
  projectCategory: { "1": "技术服务", "2": "产品销售" },
  contractNature: { RECEIVABLE: "收入合同", EXPENDITURE: "支出合同" },
  processStatus: {
    "0": "撤销",
    "1": "未开始",
    "2": "进行中",
    "3": "驳回",
    "4": "完成",
  },
  nodeStatus: {
    INCOMPLETE: "未完成",
    ADVANCE_RECEIVED: "已预收",
    SETTLED: "已结算",
    PENDING_RECEIVABLE: "待收款",
    PENDING_INVOICE: "待开票",
    PENDING_INVOICE_ADVANCE_RECEIVED: "待开票已预收",
    ADVANCE_PAYMENT: "已预付",
    PENDING_PAYMENT: "待付款",
    PENDING_RECEIPT: "待收票",
    PENDING_RECEIPT_ADVANCE_PAYMENT: "待收票已预付",
  },
};

/** 口语别名 → code */
const ALIASES: Record<string, Record<string, string>> = {
  projectType: {
    开拓项目: "1",
    开拓: "1",
    立项项目: "2",
    立项: "2",
  },
  businessType: {
    航天技术应用民品: "1",
    "航天技术应用-民品": "1",
    民品: "1",
  },
  projectTypeAttr: {
    其他: "1",
    研发: "2",
    研发类: "2",
    技改: "3",
  },
  projectCategory: {
    技术服务: "1",
    技术服务类: "1",
    产品销售: "2",
  },
  contractNature: {
    收入合同: "RECEIVABLE",
    收入: "RECEIVABLE",
    应收: "RECEIVABLE",
    支出合同: "EXPENDITURE",
    支出: "EXPENDITURE",
    应付: "EXPENDITURE",
  },
  processStatus: {
    撤销: "0",
    未开始: "1",
    进行中: "2",
    驳回: "3",
    完成: "4",
  },
  nodeStatus: {
    未完成: "INCOMPLETE",
    已预收: "ADVANCE_RECEIVED",
    已结算: "SETTLED",
    待收款: "PENDING_RECEIVABLE",
    待开票: "PENDING_INVOICE",
    待开票已预收: "PENDING_INVOICE_ADVANCE_RECEIVED",
    已预付: "ADVANCE_PAYMENT",
    待付款: "PENDING_PAYMENT",
    待收票: "PENDING_RECEIPT",
    待收票已预付: "PENDING_RECEIPT_ADVANCE_PAYMENT",
  },
};

function compact(s: string): string {
  return s.trim().replace(/\s+/g, "");
}

export function mapTerm(field: string, input: string): MapResult {
  const labels = LABELS[field];
  const aliases = ALIASES[field] ?? {};
  if (!labels) {
    return {
      ok: false,
      field,
      input,
      hint: `未知字段 ${field}，可选：${Object.keys(LABELS).join(", ")}`,
    };
  }

  const raw = input.trim();
  const key = compact(input);

  if (labels[raw]) {
    return { ok: true, field, code: raw, label: labels[raw] };
  }
  if (aliases[raw]) {
    const code = aliases[raw];
    return { ok: true, field, code, label: labels[code] ?? raw };
  }
  if (aliases[key]) {
    const code = aliases[key];
    return { ok: true, field, code, label: labels[code] ?? raw };
  }

  const options = Object.entries(labels)
    .map(([code, label]) => `${label}→${code}`)
    .join("；");
  return {
    ok: false,
    field,
    input,
    hint: `无法映射「${input}」。可选：${options}`,
  };
}

export function labelOf(
  field: string,
  code: string | null | undefined,
): string {
  if (code == null || code === "") return "";
  return LABELS[field]?.[String(code)] ?? String(code);
}

export function tryMapOptional(
  field: string,
  input: string | undefined,
): { code?: string; error?: string } {
  if (input == null || input === "") return {};
  const mapped = mapTerm(field, input);
  if (!mapped.ok) return { error: mapped.hint };
  return { code: mapped.code };
}
