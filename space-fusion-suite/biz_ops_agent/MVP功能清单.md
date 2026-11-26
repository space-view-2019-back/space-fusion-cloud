# 智能体 Agent 一期功能清单（MVP）

> 版本：v1.0 ｜ 日期：2026-11-12
> 依据：`api-docs/README.md` 及目录下 7 个接口文档
> 服务前缀：`http://10.67.206.11:32101/space-fusion-biz-ops`

## 1. 目标与范围

**一句话目标**：把「项目 + 合同 + 节点」的只读数据，变成**一句话能查档案、每天能出逾期清单**的对话式智能体。

一期共 9 项能力，全部基于现有 7 个只读接口，不新增接口、不接写操作、不依赖外部系统。

| 编号 | 能力 | 类型 | 优先级 |
| --- | --- | --- | --- |
| A1 | 项目按名称 / 编号模糊检索 | 查询 | P0 |
| A2 | 项目按类型、类别、属性、经费渠道、负责人筛选 | 查询 | P0 |
| A3 | 查单个项目完整立项信息 | 查询 | P0 |
| A4 | 查项目附件清单 | 查询 | P0 |
| A5 | 合同按名称 / 编号 / 对方单位 / 所属项目 / 经办人检索 | 查询 | P0 |
| A6 | 查单个合同完整结构（合同头 + 标的 + 节点 + 付款明细） | 查询 | P0 |
| B1 | 项目 360 档案（跨实体穿透） | 编排 | P0 |
| D1 | 逾期未完节点巡检 | 巡检 | P0 |
| E2 | 每日 / 每周异常巡检报告 | 产出物 | P0 |

**一期不做**：创建或修改项目、合同、节点；节点确认与发票 / 拨款回填；钉钉关联；发起审批；收款 / 收入 / 预算方案查询；数据版本对比；附件正文解析；消息主动推送。这些需要另接写接口（`contract/save`、`contract/node/*` 等）或外部能力。

## 2. 数据基础

| # | 接口 | 方法 | 用途 | 一期用于 |
| --- | --- | --- | --- | --- |
| 1 | `/project/pageQuery` | POST | 项目分页列表（含预算、周期、审批状态） | A1、A2、B1 |
| 2 | `/project/detail` | POST | 项目全量详情（含附件、交付物、进度安排） | A3、A4、B1 |
| 3 | `/contract/page` | POST | 合同分页列表，返回 `合同 → 标的 → 节点 → 付款明细` 完整嵌套树 | A5、A6、B1、D1、E2 |
| 4 | `/contract/detail` | POST | 单合同完整结构 | A6、B1 |
| 5 | `/contract/node/detail` | POST | 单节点详情 | A6、D1（复核） |
| 6 | `/model/contractPlanList` | POST | 按 `modelIds[]` 取合同计划 | **不纳入**（无对应 Tool） |
| 7 | `/customDict/listByLabel` | POST | 按 `label` 取字典字符串 | **不作为业务 Tool**；仅用于启动时拉取大模型配置 `BIZ_OPS_AGNET_CFG` |

> 关键事实：`contract/page` 一次调用即可返回完整嵌套结构，是 D1 巡检与 E2 报告的**唯一全量数据源**。项目侧预算 / 周期字段见 `project-pageQuery.md`，立项详情字段见 `project-detail.md`。

## 3. 公共约定（所有功能共同遵守）

### 3.1 请求与响应

- 7 个接口均为 `POST`，请求体 `application/json`；**唯一例外** `customDict/listByLabel` 无请求体，`label` 走 URL query。
- 响应统一为 `CommonResponse<T>`：`status`（boolean）、`code`（**字符串**枚举，如 `"200"`，不是 HTTP 状态码）、`msg`、`info`（业务数据）。工具层必须先判 `status` 与 `code` 再取 `info`，失败时把 `msg` 转成用户可读提示，禁止把空 `info` 当作"查无数据"。
- 业务错误码需识别：`20011`（未授权）、`90003`（参数校验失败）、`99999`（失败）、`503`（服务不可用）等。

### 3.2 分页自动遍历

接口不支持按时间区间、金额区间、节点状态、承研单位筛选，也缺少排序条件。凡涉及全量统计或巡检，工具层必须：

1. 以 `size = 200`（可按实测调整）、`current` 从 1 开始翻页；
2. 依据 `info.total` / `info.pages` 判断是否取完；
3. 合并 `info.records` 后在本地过滤与计算；
4. 单次会话内缓存结果，避免重复拉取。

**禁止**只取第一页就下结论。

### 3.3 枚举术语映射（中文口语 → 接口参数）

| 参数 | 取值 | 中文含义 |
| --- | --- | --- |
| `contractNature` | `RECEIVABLE` / `EXPENDITURE` | 收入合同 / 支出合同 |
| `processStatus` | `0` / `1` / `2` / `3` / `4` | 撤销 / 未开始 / 进行中 / 驳回 / 完成 |
| `nodeStatus` | `INCOMPLETE`、`ADVANCE_RECEIVED`、`SETTLED`、`PENDING_RECEIVABLE`、`PENDING_INVOICE`、`PENDING_INVOICE_ADVANCE_RECEIVED`、`ADVANCE_PAYMENT`、`PENDING_PAYMENT`、`PENDING_RECEIPT`、`PENDING_RECEIPT_ADVANCE_PAYMENT` | 未完成、已预收、已结算、待收款、待开票、待开票已预收、已预付、待付款、待收票、待收票已预付 |

映射必须做成**显式字典**并由工具层完成转换，不让大模型自由猜测枚举值；遇到无法映射的说法先向用户澄清。

### 3.4 计算下沉与防幻觉

- 求和、分组、日期比较、逾期天数、金额核对一律用确定性函数执行，大模型只负责编排与表述，不得心算。
- 回答中的每个数字必须来自工具返回值，并在报告中标注来源接口与数据获取时间。
- 项目金额单位为**万元**；合同金额单位文档未标注，上线前实测确认（见第 8 节），在此之前报告中对合同金额统一标注"单位待确认"。

### 3.5 字段清洗

解析时忽略 Springdoc 误识别的 Java 方法字段：`dingCountMap` 下的 `opaque` / `acquire` / `andIncrement` / `andDecrement` / `plain`，以及各层的 `add`。其余字段以服务端实际 JSON 为准。

### 3.6 输出规范

- 列表类回答给出总数、分页说明与关键列；详情类回答按「基本信息 / 金额 / 进度 / 附件」分组。
- 同名歧义（多个项目 / 合同匹配）时列出候选并请用户确认，不擅自任选一条。
- 多轮对话中携带已解析的 `projectId` / `contractId` / `nodeId`，支持"刚才那批里金额最大的三个"这类指代。

## 4. 功能规格

### A1 项目按名称 / 编号模糊检索

- **示例问法**："查一下 XX 项目"、"项目编号 PRJ-2026-001 是哪个"
- **调用链**：`project/pageQuery`
- **入参**：`{ "projectQuery": "<用户关键词>", "size": 20, "current": 1 }`；`projectQuery` 同时匹配项目名称与项目编号
- **输出**：`id`、`projectName`、`projectNumber`、`projectType`、`projectCategory`、`projectLeaderName`、`undertakingUnit`、`budgetEstimate`、`devStartDate` / `devEndDate`、`processStatus`、`total`
- **验收**：关键词能命中名称与编号；无结果时明确回答"未找到"而非编造；多条结果时列候选

### A2 项目条件筛选

- **示例问法**："列出所有研发类的立项项目"、"技术服务类项目有多少，概算合计多少"
- **调用链**：`project/pageQuery`（必要时全量遍历）
- **入参**：按 3.3 映射表转换 `projectType` / `businessType` / `projectTypeAttr` / `projectCategory`；`fundingChannel`、`projectLeaderId` 为**精确匹配**
- **输出**：筛选后列表 + 项目数 + `budgetEstimate` / `estimatedTotalCost` 合计
- **验收**：中文枚举正确转换；精确匹配字段不做模糊化；分页遍历后统计值与 `total` 一致

### A3 查单个项目完整立项信息

- **示例问法**："XX 项目的立项依据、交付物、进度安排、备注是什么"
- **调用链**：`project/pageQuery`（名称 → `id`）→ `project/detail`
- **入参**：`{ "projectId": <id> }`（必填）
- **输出**：`creationDate`、`projectName`、`projectNumber`、`establishmentBasis`、`taskSourceList`、`undertakingUnit`、`projectLeaderName`、`fundingChannel`、`budgetEstimate`、`estimatedTotalCost`、`reservedCost` 与 `reservedCostCalc`、`devStartDate` / `devEndDate`、`devDurationDays` 与 `devDurationDaysCalc`、`deliverables`、`schedulePlan`、`otherNotes`、`createdByName` / `updatedAt`
- **验收**：两步链路自动完成，用户无需提供 ID；生效值与系统计算值**分列展示**不混用

### A4 查项目附件清单

- **示例问法**："XX 项目都传了哪些附件"
- **调用链**：`project/pageQuery` → `project/detail`
- **输出**：`attachmentList[].fileName`、`fileUrl`、`fileSize`（字节，转 KB/MB 展示）；无附件时明确说明
- **验收**：只列清单与链接，**不尝试读取附件正文**（一期不接文件解析）

### A5 合同检索

- **示例问法**："XX 单位签了哪些合同"、"查编号 HT-2026-001"、"XX 项目相关的收入合同"
- **调用链**：`contract/page`
- **入参**：`contractName` / `contractNumber` / `counterpartyUnit` / `projectName` 为**模糊查询**；`contractNature` 按映射转换；`contractHandlerId`、`id` 为精确条件
- **输出**：`id`、`contractName`、`contractNumber`、`counterpartyUnit`、`contractNature`、`signingDate`、`taxTotalAmount`、`totalAmount`、`accumulatedRatio`、`projectNames`、`updatedAt`、`total`
- **验收**：模糊与精确条件不混用；收入 / 支出合同可正确区分；统计口径为全量遍历结果

### A6 查单个合同完整结构

- **示例问法**："HT-2026-001 有哪些节点，各自金额和计划时间"、"这个节点的付款流水"
- **调用链**：`contract/page`（名称 / 编号 → `id`）→ `contract/detail`；节点下钻可再调 `contract/node/detail`
- **入参**：`{ "contractId": <id> }`；节点详情 `{ "nodeId": <id> }`
- **输出**（按三层分组）：
  - 合同头：`contractNumber`、`counterpartyUnit`、`contractNature`、`signingDate`、`procurementMethod`、`taxTotalAmount`、`totalAmount`、`taxRates`、`accumulatedRatio`
  - 标的 `subjectList[]`：`subjectContent`、`taxAmount`、`amount`、`taxRate`、`quantity`、`projectId`、`projectName`
  - 节点 `subjectNodeList[]`：`nodeId`、`nodeName`、`plannedDate`、`actualCompletionDate`、`taxNodeAmount`、`taxValidNodeAmount`、`nodeStatus`、`completeNodeInvoice`、`invoiceTotal`、`paymentInfos[].amount / .date`
- **验收**：三层结构不扁平化丢失归属；`nodeStatus` 显示中文；付款明细按日期列出

### B1 项目 360 档案（跨实体穿透）

- **示例问法**："给我 XX 项目的完整档案"、"这个项目的预算和已签合同对得上吗"
- **调用链**：
  1. `project/pageQuery` → `projectId`；
  2. `project/detail` → 立项全量信息；
  3. `contract/page`（`projectName` 模糊 + 全量遍历）→ 关联合同；并以 `subjectList[].projectId == projectId` 做精确归属校验；
  4. 汇总关联合同的 `taxTotalAmount` / `totalAmount` / `accumulatedRatio` 与节点进度；
  5. 按需 `contract/detail` / `contract/node/detail` 下钻。
- **输出结构**：
  | 分区 | 内容 |
  | --- | --- |
  | 立项信息 | 名称、编号、类型、承研单位、负责人、立项依据、任务来源、经费渠道 |
  | 预算与成本 | 经费概算、预计总成本、预留费用（生效值 / 计算值）、研制周期（生效值 / 计算值） |
  | 进度与交付 | 研制起止、启动时间、交付物、进度安排、审批状态 |
  | 关联合同 | 合同数、含税 / 未税金额合计、按收入 / 支出分组、完成率 |
  | 节点进度 | 节点总数、已结算数、未完成数、最近计划日期 |
  | 附件 | 附件清单及齐套性提示 |
  | 一致性提示 | 概算与关联合同总额对比、`projectId` 归属核对结果 |
- **验收**：一次提问完成全链路，无需用户中途给 ID；每个数字可追溯到具体接口；关联不到合同时明确说明"未找到关联合同"，不推断

### D1 逾期未完节点巡检

- **示例问法**："现在有哪些节点逾期了"、"XX 项目有没有超期节点"
- **数据源**：`contract/page` **全量遍历**（接口无按日期 / 状态过滤条件）；必要时用 `contract/node/detail` 复核单节点
- **判定规则**（三条同时满足）：
  1. `plannedDate < 今天`（`yyyy-MM-dd` 比较）；
  2. `actualCompletionDate` 为空；
  3. `nodeStatus != "SETTLED"`。
- **输出字段**：合同编号 / 名称、对方单位、合同性质、标的内容、所属项目名、节点 ID / 名称、`plannedDate`、`taxNodeAmount`、`taxValidNodeAmount`、`nodeStatus`、**逾期天数**、`contractHandlerId`
- **输出能力**：支持按项目 / 对方单位 / 合同性质分组，按逾期天数或金额排序，取 Top N
- **验收**：以 2026-11-12 为基准日可复算；`SETTLED` 节点不被误报；`plannedDate` 为空的节点单独归入"待补计划日期"而非逾期；全量遍历后节点总数与逐页数一致

### E2 每日 / 每周异常巡检报告

- **触发**：用户主动提问，或定时任务（一期报告规则**仅含 D1**，D2–D10 后续接入）
- **数据源**：D1 结果 + 当次扫描的项目 / 合同汇总
- **报告结构**：
  1. **概览**：扫描合同数、标的数、节点数、逾期节点数、涉及金额、生成时间、数据获取时间
  2. **分布**：按所属项目 / 对方单位 / 合同性质分组的逾期数量与金额
  3. **重点清单**：逾期天数 Top 10、金额 Top 10
  4. **明细表**：D1 全部输出字段
  5. **待办建议**：按 `projectLeaderName` / `contractHandlerId` 归集的催办清单，标注"建议确认 / 建议催办"，**明确标注为建议、未执行**
  6. **口径与来源**：判定规则原文、涉及接口列表、金额单位说明、数据时间
- **交付格式**：Markdown（对话内 + 文件），可选 CSV / Excel 明细附件
- **验收**：概览数字与明细表可互相核对；无逾期时输出"本次巡检无逾期节点"而非空报告；报告中不含任何写操作结论

## 5. 接口 → 工具映射

| 工具名 | 对应接口 | 关键入参 | 说明 |
| --- | --- | --- | --- |
| `search_projects` | `/project/pageQuery` | `projectQuery`、枚举筛选、`size` / `current` | 内置枚举映射与自动翻页 |
| `get_project` | `/project/detail` | `projectId` | 返回立项全量信息 + 附件 |
| `search_contracts` | `/contract/page` | `contractName` / `contractNumber` / `counterpartyUnit` / `contractNature` / `projectName` | 返回完整嵌套树；支持全量模式 |
| `get_contract` | `/contract/detail` | `contractId` | 单合同三层结构 |
| `get_contract_node` | `/contract/node/detail` | `nodeId` | 节点复核 |
| `build_project_360` | 编排上述只读接口 | `projectId` / `projectQuery` | B1 项目 360 档案 |

**已移除（不实现）**：`get_contract_plans`、`get_dict`。

**本地工具（无网络调用）**：`map_terms`（中文 → 枚举）、`compute_metrics`（求和 / 分组 / 日期比较 / 逾期天数）、`detect_overdue_nodes`（D1 规则）、`render_report`（E2 模板）。

## 6. 典型编排链路

| 用户输入 | 链路 |
| --- | --- |
| "给我 XX 项目的完整档案" | `search_projects` → `get_project` → `search_contracts`（全量）→ 按 `projectId` 归属过滤 → `compute_metrics` → 按 B1 结构输出 |
| "XX 单位签了哪些合同，其中哪些节点逾期了" | `search_contracts`（`counterpartyUnit`）→ `detect_overdue_nodes` → 合并输出 |
| "出今天的巡检报告" | `search_contracts`（全量遍历）→ `detect_overdue_nodes` → `compute_metrics` → `render_report` |

## 7. 验收清单

- [ ] 7 个接口均可调通，`status` / `code` 校验生效，异常码有可读提示
- [ ] 分页自动遍历生效，全量统计值与 `total` 一致
- [ ] 中文枚举映射覆盖 3.3 全部取值，无法映射时会澄清
- [ ] A1–A6 每条示例问法均可正确回答，同名歧义会列候选
- [ ] B1 一次提问完成全链路，关联合同归属按 `projectId` 精确校验
- [ ] D1 判定规则可复算，`SETTLED` 不误报，空 `plannedDate` 单独归类
- [ ] E2 报告概览与明细可互相核对，无逾期时有明确结论
- [ ] 所有回答中的数字可追溯到接口返回值，无心算金额
- [ ] 全程无任何写操作调用

## 8. 上线前必须实测确认

| # | 待确认项 | 影响 |
| --- | --- | --- |
| 1 | 鉴权方式（文档未提供 token / 网关说明） | 所有接口能否调通 |
| 2 | 合同金额单位（项目明确为万元，合同未标注） | C / D / E 类金额结论正确性 |
| 3 | `accumulatedRatio` 是 0–1 还是 0–100 | 完成率展示与统计 |
| 4 | 单次 `size` 上限与全量数据量级 | 翻页策略与超时控制 |

## 9. 后续演进（不在一期）

1. **D2–D10 巡检规则**：延期完成、金额不符、发票缺失、付款不符、审批异常、数据质量、计划 vs 实际、按责任人催办。
2. **C 类统计看板**：按项目 / 单位 / 负责人多维分组，税率与完成率分布。
3. **定时快照**：定期全量落库形成时序，支持"本月新增多少合同""完成率变化""节点状态流转"。
4. **推送与闭环**：接消息通道实现报告推送；接写接口（`contract/save`、`contract/node/*` 等）并在人工确认后执行。
