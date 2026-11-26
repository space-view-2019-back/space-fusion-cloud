import { Type } from "@sinclair/typebox";
import type { AgentTool } from "@earendil-works/pi-agent-core";
import { asTools } from "./as-tools.js";
import { labelOf, mapTerm } from "./enums.js";
import { fetchAllPages, fetchOnePage, postDetail } from "./pagination.js";
import {
  capRows,
  daysBetween,
  formatFileSize,
  MAX_TOOL_ROWS,
  todayYmd,
  toolError,
  toolText,
  type OverdueNodeRow,
  type ToolContext,
} from "./shared.js";

export type { OverdueNodeRow } from "./shared.js";

function asRecords(value: unknown): Record<string, unknown>[] {
  return Array.isArray(value) ? (value as Record<string, unknown>[]) : [];
}

function detectFromContracts(
  contracts: Record<string, unknown>[],
  baseDate: string,
  filters?: {
    projectName?: string;
    projectId?: number;
    counterpartyUnit?: string;
    contractNature?: string;
  },
): {
  overdue: OverdueNodeRow[];
  missingPlanDate: OverdueNodeRow[];
  scanned: { contracts: number; subjects: number; nodes: number };
} {
  const overdue: OverdueNodeRow[] = [];
  const missingPlanDate: OverdueNodeRow[] = [];
  let subjects = 0;
  let nodes = 0;

  for (const c of contracts) {
    if (
      filters?.counterpartyUnit &&
      !String(c.counterpartyUnit ?? "").includes(filters.counterpartyUnit)
    ) {
      continue;
    }
    if (
      filters?.contractNature &&
      String(c.contractNature) !== filters.contractNature
    ) {
      continue;
    }

    for (const s of asRecords(c.subjectList)) {
      subjects += 1;
      if (
        filters?.projectId != null &&
        Number(s.projectId) !== Number(filters.projectId)
      ) {
        continue;
      }
      if (filters?.projectName) {
        const subjectName = String(s.projectName ?? "").trim();
        const names = Array.isArray(c.projectNames)
          ? (c.projectNames as string[]).join(",")
          : String(c.projectNames ?? "");
        const hit =
          subjectName.includes(filters.projectName) ||
          names.includes(filters.projectName);
        if (!hit) continue;
      }

      for (const n of asRecords(s.subjectNodeList)) {
        nodes += 1;
        const plannedDate = n.plannedDate ? String(n.plannedDate) : "";
        const actual = n.actualCompletionDate;
        const status = String(n.nodeStatus ?? "");
        const row: OverdueNodeRow = {
          contractId: c.id,
          contractNumber: c.contractNumber,
          contractName: c.contractName,
          counterpartyUnit: c.counterpartyUnit,
          contractNature: c.contractNature,
          contractNatureLabel: labelOf(
            "contractNature",
            String(c.contractNature ?? ""),
          ),
          contractHandlerId: c.contractHandlerId,
          subjectContent: s.subjectContent,
          projectId: s.projectId,
          projectName: s.projectName,
          nodeId: n.nodeId ?? n.id,
          nodeName: n.nodeName,
          plannedDate,
          taxNodeAmount: Number(n.taxNodeAmount) || 0,
          taxValidNodeAmount: n.taxValidNodeAmount,
          nodeStatus: n.nodeStatus,
          nodeStatusLabel: labelOf("nodeStatus", status),
          overdueDays: plannedDate ? daysBetween(plannedDate, baseDate) : 0,
        };

        if (!plannedDate) {
          missingPlanDate.push(row);
          continue;
        }
        const isOverdue =
          plannedDate < baseDate &&
          (actual == null || actual === "") &&
          status !== "SETTLED";
        if (isOverdue) overdue.push(row);
      }
    }
  }

  return {
    overdue,
    missingPlanDate,
    scanned: { contracts: contracts.length, subjects, nodes },
  };
}

/** 报告明细表最多列出的行数（概览与金额仍为全量口径）。 */
const DETAIL_ROWS = 200;

/** 报告「分布」小节每类最多列出的条目数。 */
const DISTRIBUTION_ROWS = 20;

export function createLocalTools(ctx: ToolContext): AgentTool[] {
  const { config, token, cache } = ctx;

  const map_terms = {
    name: "map_terms",
    label: "术语映射",
    description:
      "将中文口语映射为接口枚举值（projectType/businessType/projectTypeAttr/projectCategory/contractNature/processStatus/nodeStatus）。无法映射时返回澄清提示。",
    parameters: Type.Object({
      field: Type.String(),
      input: Type.String(),
    }),
    execute: async (_id: string, params: any) => {
      const result = mapTerm(String(params.field), String(params.input));
      return toolText(result);
    },
  };

  const compute_metrics = {
    name: "compute_metrics",
    label: "指标计算",
    description:
      "对工具返回的数值做确定性求和/分组/排序（防幻觉）。不要让模型心算金额。",
    parameters: Type.Object({
      items: Type.Array(Type.Record(Type.String(), Type.Any())),
      sumFields: Type.Optional(Type.Array(Type.String())),
      groupBy: Type.Optional(Type.String()),
      sortBy: Type.Optional(Type.String()),
      sortOrder: Type.Optional(
        Type.Union([Type.Literal("asc"), Type.Literal("desc")]),
      ),
      topN: Type.Optional(Type.Number()),
    }),
    execute: async (_id: string, params: any) => {
      let items = [...(params.items as Record<string, unknown>[])];
      const sumFields = (params.sumFields ?? []) as string[];
      const sums: Record<string, number> = {};
      for (const f of sumFields) {
        sums[f] = items.reduce((s, it) => s + (Number(it[f]) || 0), 0);
      }

      let groups: Record<string, { count: number; sums: Record<string, number> }> | undefined;
      if (params.groupBy) {
        groups = {};
        for (const it of items) {
          const key = String(it[params.groupBy as string] ?? "(空)");
          if (!groups[key]) {
            groups[key] = { count: 0, sums: {} };
            for (const f of sumFields) groups[key].sums[f] = 0;
          }
          groups[key].count += 1;
          for (const f of sumFields) {
            groups[key].sums[f] += Number(it[f]) || 0;
          }
        }
      }

      if (params.sortBy) {
        const sortBy = String(params.sortBy);
        const dir = params.sortOrder === "asc" ? 1 : -1;
        items.sort(
          (a, b) => dir * ((Number(a[sortBy]) || 0) - (Number(b[sortBy]) || 0)),
        );
      }
      if (params.topN != null && params.topN > 0) {
        items = items.slice(0, Number(params.topN));
      }

      return toolText({
        ok: true,
        count: (params.items as unknown[]).length,
        sums,
        groups,
        items,
        amountUnitNote: "项目金额万元；合同金额单位待确认",
      });
    },
  };

  const detect_overdue_nodes = {
    name: "detect_overdue_nodes",
    label: "逾期节点巡检",
    description:
      "D1：扫描合同节点，找出 plannedDate<今天 且未完成且未 SETTLED 的逾期节点；无计划日期单独归类。默认全量拉取 contract/page；可用 useCache 复用本会话已拉取合同。",
    parameters: Type.Object({
      useCache: Type.Optional(
        Type.Boolean({ description: "优先使用本会话 search_contracts 缓存" }),
      ),
      projectName: Type.Optional(Type.String()),
      projectId: Type.Optional(Type.Number()),
      counterpartyUnit: Type.Optional(Type.String()),
      contractNature: Type.Optional(Type.String()),
      baseDate: Type.Optional(
        Type.String({ description: "基准日 yyyy-MM-dd，默认今天" }),
      ),
      sortBy: Type.Optional(
        Type.Union([
          Type.Literal("overdueDays"),
          Type.Literal("taxNodeAmount"),
        ]),
      ),
      topN: Type.Optional(Type.Number()),
    }),
    execute: async (_id: string, params: any) => {
      try {
        const baseDate = (params.baseDate as string) || todayYmd();
        let contracts: Record<string, unknown>[] = [];
        // 数据获取时间必须跟随「本次实际使用的那批数据」，
        // 不能回落到缓存里的旧时间戳，否则报告口径会被误读。
        let dataFetchedAt = new Date().toISOString();
        let scanTruncated = false;

        const natureFilter = params.contractNature
          ? mapTerm("contractNature", String(params.contractNature))
          : null;
        if (natureFilter && !natureFilter.ok) return toolError(natureFilter.hint);

        // 缓存里只放「无过滤条件的全量扫描」结果：带过滤条件的扫描结果
        // 不能覆盖它，否则后续巡检会漏掉范围外的合同。
        if (params.useCache && cache.contracts) {
          contracts = cache.contracts as Record<string, unknown>[];
          dataFetchedAt = cache.contractsFetchedAt ?? dataFetchedAt;
        } else {
          const body: Record<string, unknown> = {};
          if (params.counterpartyUnit) {
            body.counterpartyUnit = params.counterpartyUnit;
          }
          if (params.projectName) body.projectName = params.projectName;
          if (natureFilter?.ok) body.contractNature = natureFilter.code;

          const all = await fetchAllPages<Record<string, unknown>>(
            config,
            token,
            "/contract/page",
            body,
          );
          contracts = all.records;
          dataFetchedAt = all.fetchedAt;
          scanTruncated = all.truncated;
          if (Object.keys(body).length === 0) {
            cache.setContracts(contracts, all.fetchedAt);
          }
        }

        const detected = detectFromContracts(contracts, baseDate, {
          projectName: params.projectName as string | undefined,
          projectId: params.projectId as number | undefined,
          counterpartyUnit: params.counterpartyUnit as string | undefined,
          contractNature: natureFilter?.ok ? natureFilter.code : undefined,
        });

        const sortBy =
          (params.sortBy as "overdueDays" | "taxNodeAmount") ?? "overdueDays";
        const sorted = [...detected.overdue].sort(
          (a, b) => Number(b[sortBy] || 0) - Number(a[sortBy] || 0),
        );
        const topN = params.topN != null && params.topN > 0 ? Number(params.topN) : undefined;
        const capped = capRows(sorted, topN ?? MAX_TOOL_ROWS);

        const amountSum = detected.overdue.reduce(
          (s, r) => s + (Number(r.taxNodeAmount) || 0),
          0,
        );
        const missingCapped = capRows(detected.missingPlanDate);

        // 完整结果留在会话缓存：报告需要全量明细，
        // 而模型手里的明细已被截断，直接回传会得到残缺报告。
        const scopeParts = [
          params.projectName ? `项目=${params.projectName}` : null,
          params.projectId != null ? `项目ID=${params.projectId}` : null,
          params.counterpartyUnit
            ? `对方单位=${params.counterpartyUnit}`
            : null,
          natureFilter?.ok ? `合同性质=${natureFilter.label}` : null,
        ].filter((part): part is string => part !== null);
        cache.setDetection({
          overdue: detected.overdue,
          missingPlanDate: detected.missingPlanDate,
          scanned: detected.scanned,
          baseDate,
          fetchedAt: dataFetchedAt,
          truncated: scanTruncated,
          scope: scopeParts.length ? scopeParts.join("，") : "全量",
        });

        const notes: string[] = [];
        if (scanTruncated) {
          notes.push("分页已达上限，本次扫描并非全量，结论需谨慎。");
        }
        if (capped.truncated) {
          notes.push(
            `明细已截断：逾期节点共 ${capped.totalCount} 个，返回前 ${capped.returnedCount} 个；数量与金额合计基于全量。`,
          );
        }
        if (missingCapped.truncated) {
          notes.push(
            `待补计划日期明细已截断：共 ${missingCapped.totalCount} 个，返回前 ${missingCapped.returnedCount} 个。`,
          );
        }
        if (detected.overdue.length === 0) {
          notes.push("本次巡检无逾期节点");
        }

        return toolText({
          ok: true,
          source: "/contract/page",
          rule:
            "plannedDate < 今天 AND actualCompletionDate 为空 AND nodeStatus != SETTLED",
          baseDate,
          fetchedAt: dataFetchedAt,
          scanned: detected.scanned,
          overdueCount: detected.overdue.length,
          overdueAmountSum: amountSum,
          amountUnit: "单位待确认",
          overdue: capped.rows,
          overdueReturnedCount: capped.returnedCount,
          overdueTruncated: capped.truncated,
          missingPlanDateCount: detected.missingPlanDate.length,
          missingPlanDate: missingCapped.rows,
          missingPlanDateTruncated: missingCapped.truncated,
          note: notes.length ? notes.join(" ") : undefined,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const render_report = {
    name: "render_report",
    label: "巡检报告",
    description:
      "E2：根据逾期巡检结果生成 Markdown 异常巡检报告（本期仅含 D1 规则）。可先 detect_overdue_nodes，再把结果传入；或 set runDetect=true 自动巡检。",
    parameters: Type.Object({
      runDetect: Type.Optional(
        Type.Boolean({ description: "true 时先执行全量 D1 巡检" }),
      ),
      title: Type.Optional(Type.String()),
      overdue: Type.Optional(
        Type.Array(Type.Record(Type.String(), Type.Any())),
      ),
      scanned: Type.Optional(
        Type.Object({
          contracts: Type.Number(),
          subjects: Type.Number(),
          nodes: Type.Number(),
        }),
      ),
      baseDate: Type.Optional(Type.String()),
      fetchedAt: Type.Optional(Type.String()),
    }),
    execute: async (_id: string, params: any) => {
      try {
        let overdue = (params.overdue ?? []) as OverdueNodeRow[];
        let scanned = (params.scanned as
          | { contracts: number; subjects: number; nodes: number }
          | undefined) ?? {
          contracts: 0,
          subjects: 0,
          nodes: 0,
        };
        let baseDate = (params.baseDate as string) || todayYmd();
        let fetchedAt = (params.fetchedAt as string) || new Date().toISOString();
        let scope = "全量";
        let scanTruncated = false;

        // 优先复用会话内的完整巡检结果：模型手里的明细已被截断，
        // 直接回传会得到残缺报告。缓存里的结果是同一巡检的权威全量口径。
        const cachedDetection = cache.detection;
        if (cachedDetection && cachedDetection.baseDate === baseDate) {
          overdue = cachedDetection.overdue;
          scanned = cachedDetection.scanned;
          fetchedAt = cachedDetection.fetchedAt;
          scope = cachedDetection.scope;
          scanTruncated = cachedDetection.truncated;
        } else if (params.runDetect === true || params.overdue == null) {
          // 仅当显式 runDetect，或未传入 overdue 时自动巡检；
          // 传入空数组表示「无逾期」，不再误触发全量扫描。
          // 复用会话内的全量合同集合，避免同一会话重复全量拉取。
          const cached = cache.contracts;
          const contracts = cached
            ? (cached as Record<string, unknown>[])
            : null;
          if (contracts) {
            const detected = detectFromContracts(contracts, baseDate);
            overdue = detected.overdue;
            scanned = detected.scanned;
            fetchedAt = cache.contractsFetchedAt ?? fetchedAt;
          } else {
            const all = await fetchAllPages<Record<string, unknown>>(
              config,
              token,
              "/contract/page",
              {},
            );
            cache.setContracts(all.records, all.fetchedAt);
            const detected = detectFromContracts(all.records, baseDate);
            overdue = detected.overdue;
            scanned = detected.scanned;
            fetchedAt = all.fetchedAt;
          }
        }

        const byProject: Record<string, { count: number; amount: number }> = {};
        const byUnit: Record<string, { count: number; amount: number }> = {};
        const byNature: Record<string, { count: number; amount: number }> = {};
        const byHandler: Record<string, number> = {};

        for (const r of overdue) {
          const pk = String(r.projectName ?? "(无项目)");
          const uk = String(r.counterpartyUnit ?? "(无对方单位)");
          const nk = String(r.contractNatureLabel || r.contractNature || "(无)");
          const hk = String(r.contractHandlerId ?? "(无经办人)");
          byProject[pk] ??= { count: 0, amount: 0 };
          byUnit[uk] ??= { count: 0, amount: 0 };
          byNature[nk] ??= { count: 0, amount: 0 };
          byProject[pk].count += 1;
          byProject[pk].amount += Number(r.taxNodeAmount) || 0;
          byUnit[uk].count += 1;
          byUnit[uk].amount += Number(r.taxNodeAmount) || 0;
          byNature[nk].count += 1;
          byNature[nk].amount += Number(r.taxNodeAmount) || 0;
          byHandler[hk] = (byHandler[hk] ?? 0) + 1;
        }

        const amountSum = overdue.reduce(
          (s, r) => s + (Number(r.taxNodeAmount) || 0),
          0,
        );
        const topDays = [...overdue]
          .sort((a, b) => b.overdueDays - a.overdueDays)
          .slice(0, 10);
        const topAmount = [...overdue]
          .sort((a, b) => b.taxNodeAmount - a.taxNodeAmount)
          .slice(0, 10);

        const title =
          (params.title as string) || "每日异常巡检报告（逾期节点）";
        const md: string[] = [];
        md.push(`# ${title}`);
        md.push("");
        md.push(`生成时间：${new Date().toISOString()}`);
        md.push(`数据获取时间：${fetchedAt}`);
        md.push(`基准日：${baseDate}`);
        md.push("");
        md.push("## 1. 概览");
        md.push(`- 巡检范围：${scope}`);
        md.push(`- 扫描合同数：${scanned.contracts}`);
        md.push(`- 标的数：${scanned.subjects}`);
        md.push(`- 节点数：${scanned.nodes}`);
        md.push(`- 逾期节点数：${overdue.length}`);
        md.push(`- 涉及金额合计：${amountSum}（单位待确认）`);
        if (scanTruncated) {
          md.push(
            "- **注意：分页已达上限，本次扫描并非全量，上述统计不完整**",
          );
        }
        md.push("");
        if (overdue.length === 0) {
          md.push("**本次巡检无逾期节点。**");
        } else {
          md.push("## 2. 分布");
          const topEntries = (
            groups: Record<string, { count: number; amount: number }>,
          ) =>
            Object.entries(groups)
              .sort((a, b) => b[1].count - a[1].count)
              .slice(0, DISTRIBUTION_ROWS);
          md.push("### 按项目");
          for (const [k, v] of topEntries(byProject)) {
            md.push(`- ${k}：${v.count} 个，金额 ${v.amount}`);
          }
          md.push("### 按对方单位");
          for (const [k, v] of topEntries(byUnit)) {
            md.push(`- ${k}：${v.count} 个，金额 ${v.amount}`);
          }
          md.push("### 按合同性质");
          for (const [k, v] of topEntries(byNature)) {
            md.push(`- ${k}：${v.count} 个，金额 ${v.amount}`);
          }
          md.push("");
          md.push("## 3. 重点清单");
          md.push("### 逾期天数 Top 10");
          for (const r of topDays) {
            md.push(
              `- ${r.contractNumber} / ${r.nodeName}：逾期 ${r.overdueDays} 天，金额 ${r.taxNodeAmount}`,
            );
          }
          md.push("### 金额 Top 10");
          for (const r of topAmount) {
            md.push(
              `- ${r.contractNumber} / ${r.nodeName}：金额 ${r.taxNodeAmount}，逾期 ${r.overdueDays} 天`,
            );
          }
          md.push("");
          md.push("## 4. 明细表");
          md.push(
            "| 合同编号 | 对方单位 | 项目 | 节点 | 计划日期 | 逾期天 | 金额 | 状态 |",
          );
          md.push("| --- | --- | --- | --- | --- | --- | --- | --- |");
          // 明细表最多列 DETAIL_ROWS 行：概览与金额合计仍是全量口径，
          // 截断时必须写明，否则读者会误以为表已列全。
          const detail = capRows(overdue, DETAIL_ROWS);
          for (const r of detail.rows) {
            md.push(
              `| ${r.contractNumber} | ${r.counterpartyUnit} | ${r.projectName} | ${r.nodeName} | ${r.plannedDate} | ${r.overdueDays} | ${r.taxNodeAmount} | ${r.nodeStatusLabel} |`,
            );
          }
          if (detail.truncated) {
            md.push(
              `> 明细表仅列前 ${detail.returnedCount} 条，共 ${detail.totalCount} 条；上方数量与金额合计为全量口径。`,
            );
          }
          md.push("");
          md.push("## 5. 待办建议（建议、未执行）");
          for (const [handler, count] of Object.entries(byHandler)) {
            md.push(
              `- 经办人 ${handler}：建议催办 ${count} 个逾期节点（建议确认 / 建议催办，未执行任何写操作）`,
            );
          }
        }
        md.push("");
        md.push("## 6. 口径与来源");
        md.push(
          "- 判定规则：plannedDate < 今天 AND actualCompletionDate 为空 AND nodeStatus != SETTLED",
        );
        md.push("- 接口：/contract/page（全量翻页）");
        md.push("- 合同金额单位：单位待确认；项目金额单位：万元");
        md.push("- 本期报告规则仅含 D1，不含写操作结论");

        return toolText({
          ok: true,
          markdown: md.join("\n"),
          overview: {
            ...scanned,
            overdueCount: overdue.length,
            overdueAmountSum: amountSum,
          },
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const build_project_360 = {
    name: "build_project_360",
    label: "项目360档案",
    description:
      "B1：一次生成项目完整档案（立项+预算+合同汇总+节点进度+附件+一致性提示）。传 projectId 或 projectQuery。",
    parameters: Type.Object({
      projectId: Type.Optional(Type.Number()),
      projectQuery: Type.Optional(Type.String()),
    }),
    execute: async (_id: string, params: any) => {
      try {
        let projectId = params.projectId as number | undefined;
        let projectName = "";
        if (projectId == null) {
          if (!params.projectQuery) {
            return toolError("请提供 projectId 或 projectQuery");
          }
          const page = await fetchOnePage<Record<string, unknown>>(
            config,
            token,
            "/project/pageQuery",
            {
              projectQuery: String(params.projectQuery),
              size: 20,
              current: 1,
            },
          );
          if (page.records.length === 0) {
            return toolError(`未找到项目：${params.projectQuery}`);
          }
          if (page.records.length > 1) {
            return toolText({
              ok: false,
              needConfirm: true,
              message: "命中多条项目，请确认后重试",
              candidates: page.records.map((p) => ({
                id: p.id,
                projectName: p.projectName,
                projectNumber: p.projectNumber,
              })),
            });
          }
          projectId = Number(page.records[0].id);
          projectName = String(page.records[0].projectName ?? "");
        }

        const { data: detail, fetchedAt: projectFetchedAt } =
          await postDetail<Record<string, unknown>>(config, token, "/project/detail", {
            projectId,
          });
        projectName = String(detail.projectName ?? projectName);

        const contractsPage = await fetchAllPages<Record<string, unknown>>(
          config,
          token,
          "/contract/page",
          { projectName },
        );
        // 按项目名过滤的结果不是全量数据，不能写入全量缓存。

        const linked = contractsPage.records.filter((c) =>
          asRecords(c.subjectList).some(
            (s) => Number(s.projectId) === Number(projectId),
          ),
        );
        const fuzzyOnly = contractsPage.records.filter(
          (c) =>
            !asRecords(c.subjectList).some(
              (s) => Number(s.projectId) === Number(projectId),
            ),
        );

        let taxSum = 0;
        let totalSum = 0;
        let nodeTotal = 0;
        let settled = 0;
        let incomplete = 0;
        const plannedDates: string[] = [];
        let receivableCount = 0;
        let expenditureCount = 0;

        for (const c of linked) {
          taxSum += Number(c.taxTotalAmount) || 0;
          totalSum += Number(c.totalAmount) || 0;
          if (c.contractNature === "RECEIVABLE") receivableCount += 1;
          if (c.contractNature === "EXPENDITURE") expenditureCount += 1;
          for (const s of asRecords(c.subjectList)) {
            if (Number(s.projectId) !== Number(projectId)) continue;
            for (const n of asRecords(s.subjectNodeList)) {
              nodeTotal += 1;
              if (String(n.nodeStatus) === "SETTLED") settled += 1;
              else incomplete += 1;
              if (n.plannedDate) plannedDates.push(String(n.plannedDate));
            }
          }
        }
        plannedDates.sort();

        const attachments = Array.isArray(detail.attachmentList)
          ? (detail.attachmentList as Record<string, unknown>[]).map((a) => ({
              fileName: a.fileName,
              fileUrl: a.fileUrl,
              fileSizeDisplay: formatFileSize(a.fileSize),
            }))
          : [];

        const budget = Number(detail.budgetEstimate) || 0;
        const consistency = {
          budgetEstimateWan: budget,
          linkedContractTaxTotal: taxSum,
          linkedContractTotal: totalSum,
          amountUnitNote: "概算为万元；合同金额单位待确认，不可直接与万元混比，仅作提示",
          projectIdMatchCount: linked.length,
          fuzzyNameOnlyCount: fuzzyOnly.length,
          hint:
            linked.length === 0
              ? "未找到关联合同（按 subject.projectId 精确归属）"
              : undefined,
        };

        return toolText({
          ok: true,
          sources: ["/project/pageQuery", "/project/detail", "/contract/page"],
          fetchedAt: {
            project: projectFetchedAt,
            contracts: contractsPage.fetchedAt,
          },
          立项信息: {
            projectId,
            projectName: detail.projectName,
            projectNumber: detail.projectNumber,
            projectTypeLabel: labelOf(
              "projectType",
              String(detail.projectType ?? ""),
            ),
            undertakingUnit: detail.undertakingUnit,
            projectLeaderName: detail.projectLeaderName,
            establishmentBasis: detail.establishmentBasis,
            taskSourceList: detail.taskSourceList,
            fundingChannel: detail.fundingChannel,
          },
          预算与成本: {
            budgetEstimate: detail.budgetEstimate,
            estimatedTotalCost: detail.estimatedTotalCost,
            reservedCost: detail.reservedCost,
            reservedCostCalc: detail.reservedCostCalc,
            unit: "万元",
          },
          进度与交付: {
            devStartDate: detail.devStartDate,
            devEndDate: detail.devEndDate,
            startTime: detail.startTime,
            deliverables: detail.deliverables,
            schedulePlan: detail.schedulePlan,
            processStatusLabel: labelOf(
              "processStatus",
              String(detail.processStatus ?? ""),
            ),
          },
          关联合同: {
            contractCount: linked.length,
            taxTotalAmountSum: taxSum,
            totalAmountSum: totalSum,
            amountUnit: "单位待确认",
            receivableCount,
            expenditureCount,
            contracts: linked.map((c) => ({
              id: c.id,
              contractName: c.contractName,
              contractNumber: c.contractNumber,
              contractNatureLabel: labelOf(
                "contractNature",
                String(c.contractNature ?? ""),
              ),
              taxTotalAmount: c.taxTotalAmount,
              accumulatedRatio: c.accumulatedRatio,
            })),
          },
          节点进度: {
            nodeTotal,
            settled,
            incomplete,
            latestPlannedDate: plannedDates[plannedDates.length - 1] ?? null,
          },
          附件: {
            count: attachments.length,
            attachments,
            completenessHint:
              attachments.length === 0 ? "附件未上传" : "已有附件清单（未解析正文）",
          },
          一致性提示: consistency,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  return asTools([
    map_terms,
    compute_metrics,
    detect_overdue_nodes,
    render_report,
    build_project_360,
  ]);
}
