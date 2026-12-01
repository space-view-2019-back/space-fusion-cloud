import { Type } from "@sinclair/typebox";
import type { AgentTool } from "@earendil-works/pi-agent-core";
import { asTools } from "./as-tools.js";
import { tryMapOptional, labelOf } from "./enums.js";
import { fetchAllPages, fetchOnePage, postDetail } from "./pagination.js";
import {
  capRows,
  formatFileSize,
  toolError,
  toolText,
  type ToolContext,
} from "./shared.js";

function projectSummary(p: Record<string, unknown>) {
  return {
    id: p.id,
    projectName: p.projectName,
    projectNumber: p.projectNumber,
    projectType: p.projectType,
    projectTypeLabel: labelOf("projectType", String(p.projectType ?? "")),
    projectCategory: p.projectCategory,
    projectCategoryLabel: labelOf(
      "projectCategory",
      String(p.projectCategory ?? ""),
    ),
    projectTypeAttr: p.projectTypeAttr,
    projectTypeAttrLabel: labelOf(
      "projectTypeAttr",
      String(p.projectTypeAttr ?? ""),
    ),
    projectLeaderName: p.projectLeaderName,
    projectLeaderId: p.projectLeaderId,
    undertakingUnit: p.undertakingUnit,
    fundingChannel: p.fundingChannel,
    budgetEstimate: p.budgetEstimate,
    estimatedTotalCost: p.estimatedTotalCost,
    budgetUnit: "万元",
    devStartDate: p.devStartDate,
    devEndDate: p.devEndDate,
    processStatus: p.processStatus,
    processStatusLabel: labelOf("processStatus", String(p.processStatus ?? "")),
  };
}

function contractSummary(c: Record<string, unknown>) {
  return {
    id: c.id,
    contractName: c.contractName,
    contractNumber: c.contractNumber,
    counterpartyUnit: c.counterpartyUnit,
    contractNature: c.contractNature,
    contractNatureLabel: labelOf(
      "contractNature",
      String(c.contractNature ?? ""),
    ),
    signingDate: c.signingDate,
    taxTotalAmount: c.taxTotalAmount,
    totalAmount: c.totalAmount,
    amountUnit: "单位待确认",
    accumulatedRatio: c.accumulatedRatio,
    projectNames: c.projectNames,
    contractHandlerId: c.contractHandlerId,
    updatedAt: c.updatedAt,
  };
}

export function createRemoteTools(ctx: ToolContext): AgentTool[] {
  const { config, token, cache } = ctx;

  const search_projects = {
    name: "search_projects",
    label: "检索项目",
    description:
      "按名称/编号模糊检索或按类型/类别/属性/经费渠道/负责人筛选项目（A1/A2）。支持 fetchAll 全量翻页。金额单位：万元。",
    parameters: Type.Object({
      projectQuery: Type.Optional(
        Type.String({ description: "项目名称或编号关键词（模糊）" }),
      ),
      projectType: Type.Optional(
        Type.String({ description: "项目类型：开拓项目/立项项目 或 1/2" }),
      ),
      businessType: Type.Optional(Type.String({ description: "业务类型中文或编码" })),
      projectTypeAttr: Type.Optional(
        Type.String({ description: "属性：其他/研发/技改 或 1/2/3" }),
      ),
      projectCategory: Type.Optional(
        Type.String({ description: "类别：技术服务/产品销售 或 1/2" }),
      ),
      fundingChannel: Type.Optional(
        Type.String({ description: "经费渠道（精确匹配）" }),
      ),
      projectLeaderId: Type.Optional(
        Type.Number({ description: "负责人人员ID（精确匹配；无姓名反查接口）" }),
      ),
      projectLeaderName: Type.Optional(
        Type.String({
          description: "负责人姓名：将在全量结果中本地过滤（接口无姓名查询）",
        }),
      ),
      fetchAll: Type.Optional(
        Type.Boolean({ description: "是否全量翻页后统计，默认 false" }),
      ),
      size: Type.Optional(Type.Number({ description: "页大小，默认 20" })),
      current: Type.Optional(Type.Number({ description: "页码，默认 1" })),
    }),
    execute: async (_id: string, params: any) => {
      try {
        const body: Record<string, unknown> = {};
        if (params.projectQuery) body.projectQuery = params.projectQuery;

        for (const field of [
          "projectType",
          "businessType",
          "projectTypeAttr",
          "projectCategory",
        ] as const) {
          const mapped = tryMapOptional(field, params[field] as string | undefined);
          if (mapped.error) return toolError(mapped.error);
          if (mapped.code) body[field] = mapped.code;
        }
        if (params.fundingChannel) body.fundingChannel = params.fundingChannel;
        if (params.projectLeaderId != null) {
          body.projectLeaderId = params.projectLeaderId;
        }

        const fetchAll = Boolean(params.fetchAll) || Boolean(params.projectLeaderName);
        let records: Record<string, unknown>[];
        let total: number;
        let fetchedAt: string;

        if (fetchAll) {
          const all = await fetchAllPages<Record<string, unknown>>(
            config,
            token,
            "/project/pageQuery",
            body,
          );
          records = all.records;
          total = all.total;
          fetchedAt = all.fetchedAt;
        } else {
          const page = await fetchOnePage<Record<string, unknown>>(
            config,
            token,
            "/project/pageQuery",
            {
              ...body,
              size: params.size ?? 20,
              current: params.current ?? 1,
            },
          );
          records = page.records;
          total = page.total;
          fetchedAt = page.fetchedAt;
        }

        if (params.projectLeaderName) {
          const name = String(params.projectLeaderName).trim();
          records = records.filter(
            (p) => String(p.projectLeaderName ?? "").includes(name),
          );
        }

        const list = records.map(projectSummary);
        const budgetSum = list.reduce(
          (s, p) => s + (Number(p.budgetEstimate) || 0),
          0,
        );
        const costSum = list.reduce(
          (s, p) => s + (Number(p.estimatedTotalCost) || 0),
          0,
        );

        // 统计用全量，明细截断。
        const capped = capRows(list);
        const notes: string[] = [];
        if (capped.truncated) {
          notes.push(
            `明细已截断：共 ${capped.totalCount} 条，返回前 ${capped.returnedCount} 条；金额合计基于全量。`,
          );
        }
        if (list.length === 0) {
          notes.push("未找到匹配项目");
        } else if (list.length > 1) {
          notes.push("存在多条候选，请与用户确认后再下钻详情");
        }

        return toolText({
          ok: true,
          source: "/project/pageQuery",
          fetchedAt,
          total: params.projectLeaderName ? list.length : total,
          count: list.length,
          returnedCount: capped.returnedCount,
          truncated: capped.truncated,
          fetchAll,
          budgetEstimateSum: budgetSum,
          estimatedTotalCostSum: costSum,
          budgetUnit: "万元",
          records: capped.rows,
          note: notes.length ? notes.join(" ") : undefined,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const get_project = {
    name: "get_project",
    label: "项目详情",
    description:
      "查单个项目完整立项信息与附件清单（A3/A4）。优先传 projectId；仅有名称时可先 search_projects。",
    parameters: Type.Object({
      projectId: Type.Optional(Type.Number({ description: "项目ID" })),
      projectQuery: Type.Optional(
        Type.String({ description: "若无 ID，用名称/编号检索后取唯一命中" }),
      ),
      attachmentsOnly: Type.Optional(
        Type.Boolean({ description: "为 true 时主要返回附件清单（A4）" }),
      ),
    }),
    execute: async (_id: string, params: any) => {
      try {
        let projectId = params.projectId as number | undefined;
        if (projectId == null) {
          if (!params.projectQuery) {
            return toolError("请提供 projectId 或 projectQuery");
          }
          const page = await fetchOnePage<Record<string, unknown>>(
            config,
            token,
            "/project/pageQuery",
            { projectQuery: params.projectQuery, size: 20, current: 1 },
          );
          if (page.records.length === 0) {
            return toolError(`未找到项目：${params.projectQuery}`);
          }
          if (page.records.length > 1) {
            return toolText({
              ok: false,
              needConfirm: true,
              message: "同名/关键词命中多条，请确认 projectId",
              candidates: page.records.map(projectSummary),
            });
          }
          projectId = Number(page.records[0].id);
        }

        const { data, fetchedAt } = await postDetail<Record<string, unknown>>(
          config,
          token,
          "/project/detail",
          { projectId },
        );

        const attachments = Array.isArray(data.attachmentList)
          ? (data.attachmentList as Record<string, unknown>[]).map((a) => ({
              fileName: a.fileName,
              fileUrl: a.fileUrl,
              fileSize: a.fileSize,
              fileSizeDisplay: formatFileSize(a.fileSize),
            }))
          : [];

        if (params.attachmentsOnly) {
          return toolText({
            ok: true,
            source: "/project/detail",
            fetchedAt,
            projectId,
            projectName: data.projectName,
            attachmentCount: attachments.length,
            attachments,
            note:
              attachments.length === 0
                ? "该项目暂无附件"
                : "仅列清单与链接，不读取附件正文",
          });
        }

        return toolText({
          ok: true,
          source: "/project/detail",
          fetchedAt,
          budgetUnit: "万元",
          basic: {
            id: data.id,
            creationDate: data.creationDate,
            projectName: data.projectName,
            projectNumber: data.projectNumber,
            establishmentBasis: data.establishmentBasis,
            taskSourceList: data.taskSourceList,
            undertakingUnit: data.undertakingUnit,
            projectLeaderName: data.projectLeaderName,
            fundingChannel: data.fundingChannel,
            projectTypeLabel: labelOf("projectType", String(data.projectType ?? "")),
            projectCategoryLabel: labelOf(
              "projectCategory",
              String(data.projectCategory ?? ""),
            ),
            projectTypeAttrLabel: labelOf(
              "projectTypeAttr",
              String(data.projectTypeAttr ?? ""),
            ),
          },
          amounts: {
            budgetEstimate: data.budgetEstimate,
            estimatedTotalCost: data.estimatedTotalCost,
            reservedCost: data.reservedCost,
            reservedCostCalc: data.reservedCostCalc,
            note: "reservedCost 为生效值，reservedCostCalc 为系统计算值，勿混用",
          },
          schedule: {
            devStartDate: data.devStartDate,
            devEndDate: data.devEndDate,
            devDurationDays: data.devDurationDays,
            devDurationDaysCalc: data.devDurationDaysCalc,
            startTime: data.startTime,
            deliverables: data.deliverables,
            schedulePlan: data.schedulePlan,
            otherNotes: data.otherNotes,
            note: "devDurationDays 为生效值，devDurationDaysCalc 为系统计算值，勿混用",
          },
          meta: {
            createdByName: data.createdByName,
            updatedAt: data.updatedAt,
            processStatusLabel: labelOf(
              "processStatus",
              String(data.processStatus ?? ""),
            ),
          },
          attachments,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const search_contracts = {
    name: "search_contracts",
    label: "检索合同",
    description:
      "按名称/编号/对方单位/所属项目/经办人检索合同（A5）。返回嵌套树（标的→节点→付款）。全量巡检请 fetchAll=true。合同金额单位待确认。",
    parameters: Type.Object({
      contractName: Type.Optional(Type.String()),
      contractNumber: Type.Optional(Type.String()),
      counterpartyUnit: Type.Optional(Type.String()),
      projectName: Type.Optional(Type.String()),
      contractNature: Type.Optional(
        Type.String({ description: "收入合同/支出合同 或 RECEIVABLE/EXPENDITURE" }),
      ),
      contractHandlerId: Type.Optional(Type.Number()),
      id: Type.Optional(Type.Number({ description: "合同ID精确查询" })),
      fetchAll: Type.Optional(
        Type.Boolean({ description: "全量翻页，用于统计/巡检，默认 false" }),
      ),
      includeTree: Type.Optional(
        Type.Boolean({
          description:
            "是否附带标的/节点/付款树，默认 false（仅摘要）。树体量大，仅在需要逐合同节点时开启；巡检统计请用 detect_overdue_nodes",
        }),
      ),
      size: Type.Optional(Type.Number()),
      current: Type.Optional(Type.Number()),
    }),
    execute: async (_id: string, params: any) => {
      try {
        const body: Record<string, unknown> = {};
        for (const k of [
          "contractName",
          "contractNumber",
          "counterpartyUnit",
          "projectName",
        ] as const) {
          if (params[k]) body[k] = params[k];
        }
        const nature = tryMapOptional(
          "contractNature",
          params.contractNature as string | undefined,
        );
        if (nature.error) return toolError(nature.error);
        if (nature.code) body.contractNature = nature.code;
        if (params.contractHandlerId != null) {
          body.contractHandlerId = params.contractHandlerId;
        }
        if (params.id != null) body.id = params.id;

        const fetchAll = Boolean(params.fetchAll);
        // 树体量随合同数×标的数×节点数放大：全量扫描时默认不带树，
        // 否则单次工具结果就能吃掉整个上下文窗口。
        const includeTree = Boolean(params.includeTree);

        const result = fetchAll
          ? await fetchAllPages<Record<string, unknown>>(
              config,
              token,
              "/contract/page",
              body,
            )
          : await fetchOnePage<Record<string, unknown>>(config, token, "/contract/page", {
              ...body,
              size: params.size ?? 20,
              current: params.current ?? 1,
            });

        const records = result.records;
        // 只有「无过滤条件的全量扫描」结果才能作为全量缓存复用：
        // 带过滤条件或只取第一页的结果写进去会让后续巡检漏数据。
        if (fetchAll && Object.keys(body).length === 0) {
          cache.setContracts(records, result.fetchedAt);
        }

        // 明细行截断：统计口径用全量，明细只给前 N 行，避免整棵嵌套树塞爆上下文。
        const capped = capRows(records);

        const summaries = capped.rows.map((c) => {
          const base = contractSummary(c);
          if (!includeTree) return base;
          return {
            ...base,
            subjectList: c.subjectList,
          };
        });

        const notes: string[] = [];
        if (capped.truncated) {
          notes.push(
            `明细已截断：共 ${capped.totalCount} 条，返回前 ${capped.returnedCount} 条；统计口径基于全量。`,
          );
        }
        if ("truncated" in result && result.truncated) {
          notes.push(
            "分页已达上限，本次结果并非全量，结论需谨慎。",
          );
        }
        if (records.length === 0) {
          notes.push("未找到匹配合同");
        } else if (records.length > 1) {
          notes.push("存在多条候选，请确认后再 get_contract");
        }

        return toolText({
          ok: true,
          source: "/contract/page",
          fetchedAt: result.fetchedAt,
          total: "total" in result ? result.total : records.length,
          count: records.length,
          returnedCount: capped.returnedCount,
          truncated: capped.truncated,
          fetchAll,
          amountUnit: "单位待确认",
          records: summaries,
          note: notes.length ? notes.join(" ") : undefined,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const get_contract = {
    name: "get_contract",
    label: "合同详情",
    description:
      "查单个合同完整结构：合同头 + 标的 + 节点 + 付款明细（A6）。可用 contractId，或名称/编号检索唯一命中。",
    parameters: Type.Object({
      contractId: Type.Optional(Type.Number()),
      contractNumber: Type.Optional(Type.String()),
      contractName: Type.Optional(Type.String()),
    }),
    execute: async (_id: string, params: any) => {
      try {
        let contractId = params.contractId as number | undefined;
        if (contractId == null) {
          const q: Record<string, unknown> = { size: 20, current: 1 };
          if (params.contractNumber) q.contractNumber = params.contractNumber;
          if (params.contractName) q.contractName = params.contractName;
          if (!params.contractNumber && !params.contractName) {
            return toolError("请提供 contractId 或 contractNumber/contractName");
          }
          const page = await fetchOnePage<Record<string, unknown>>(
            config,
            token,
            "/contract/page",
            q,
          );
          if (page.records.length === 0) return toolError("未找到合同");
          if (page.records.length > 1) {
            return toolText({
              ok: false,
              needConfirm: true,
              message: "命中多条合同，请确认 contractId",
              candidates: page.records.map(contractSummary),
            });
          }
          contractId = Number(page.records[0].id);
        }

        const { data, fetchedAt } = await postDetail<Record<string, unknown>>(
          config,
          token,
          "/contract/detail",
          { contractId },
        );

        const subjects = Array.isArray(data.subjectList)
          ? (data.subjectList as Record<string, unknown>[]).map((s) => ({
              subjectContent: s.subjectContent,
              taxAmount: s.taxAmount,
              amount: s.amount,
              taxRate: s.taxRate,
              quantity: s.quantity,
              projectId: s.projectId,
              projectName: s.projectName,
              subjectNodeList: Array.isArray(s.subjectNodeList)
                ? (s.subjectNodeList as Record<string, unknown>[]).map((n) => ({
                    nodeId: n.nodeId ?? n.id,
                    nodeName: n.nodeName,
                    plannedDate: n.plannedDate,
                    actualCompletionDate: n.actualCompletionDate,
                    taxNodeAmount: n.taxNodeAmount,
                    taxValidNodeAmount: n.taxValidNodeAmount,
                    nodeStatus: n.nodeStatus,
                    nodeStatusLabel: labelOf(
                      "nodeStatus",
                      String(n.nodeStatus ?? ""),
                    ),
                    completeNodeInvoice: n.completeNodeInvoice,
                    invoiceTotal: n.invoiceTotal,
                    paymentInfos: n.paymentInfos,
                  }))
                : [],
            }))
          : [];

        return toolText({
          ok: true,
          source: "/contract/detail",
          fetchedAt,
          amountUnit: "单位待确认",
          header: {
            ...contractSummary(data),
            procurementMethod: data.procurementMethod,
            taxRates: data.taxRates,
          },
          subjectList: subjects,
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  const get_contract_node = {
    name: "get_contract_node",
    label: "合同节点详情",
    description: "按 nodeId 复核单个合同节点详情（A6/D1）。",
    parameters: Type.Object({
      nodeId: Type.Number({ description: "节点ID" }),
    }),
    execute: async (_id: string, params: any) => {
      try {
        const { data, fetchedAt } = await postDetail<Record<string, unknown>>(
          config,
          token,
          "/contract/node/detail",
          { nodeId: params.nodeId as number },
        );
        return toolText({
          ok: true,
          source: "/contract/node/detail",
          fetchedAt,
          node: {
            ...data,
            nodeStatusLabel: labelOf(
              "nodeStatus",
              String(data.nodeStatus ?? ""),
            ),
          },
        });
      } catch (err) {
        return toolError(err instanceof Error ? err.message : String(err));
      }
    },
  };

  return asTools([
    search_projects,
    get_project,
    search_contracts,
    get_contract,
    get_contract_node,
  ]);
}

