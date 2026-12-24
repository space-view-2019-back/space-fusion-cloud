# 分页查询合同列表

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 分页查询合同列表 |
| 请求方法 | `POST` |
| 接口路径 | `/space-fusion-biz-ops/contract/page` |
| OpenAPI path | `/contract/page` |
| operationId | `ContractController_getContractPage` |
| 所属模块(tag) | `contractController` |
| 接口说明 | 按查询条件分页查询合同列表 |
| 请求 Content-Type | `application/json` |
| 响应 Content-Type | `*/*` |
| 数据来源 | http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs（space-fusion-biz-ops API Documentation v1.0.0） |


## 入参（请求参数）

### 请求体 `application/json`（必填）

请求体结构：`ContractPageQueryDTO`（object(ContractPageQueryDTO)）；合同分页查询DTO

| 参数路径 | 类型 | 必填 | 枚举值 | 说明 |
| --- | --- | --- | --- | --- |
| size | integer(int64) | 否 | — | 每页条数 |
| current | integer(int64) | 否 | — | 当前页码 |
| contractName | string | 否 | — | 合同名称，模糊查询 |
| contractNumber | string | 否 | — | 合同编号，模糊查询 |
| counterpartyUnit | string | 否 | — | 对方单位，模糊查询 |
| contractNature | string | 否 | RECEIVABLE(RECEIVABLE) / EXPENDITURE(EXPENDITURE) | 合同性质 |
| projectName | string | 否 | — | 所属项目名称，模糊查询 |
| contractHandlerId | integer(int64) | 否 | — | 合同经办人ID |
| id | integer(int64) | 否 | — | 数据ID |


> 分页入参为 `size`（每页条数）、`current`（当前页）。原始 DTO 继承 MyBatis-Plus `Page<T>`，已过滤框架内部字段 `orders` / `optimizeCountSql` / `searchCount` / `optimizeJoinOfCountSql` / `maxLimit` / `countId`，以及仅用于响应的 `records` / `total` / `pages`；业务查询条件字段全部保留。

> 必填判定：以 schema 的 `required` 声明为准；未声明的字段按说明中的"必填"字样标注（"非必填"/"选填"/"可选"视为否），其余为"否"。数组元素行（以 `[]` 结尾）的必填列标记为 `—`。

## 出参（响应参数）

### HTTP 200 OK

响应体结构：`CommonResponsePageContractVO`（Content-Type `*/*`）

| 字段路径 | 类型 | 枚举值 | 说明 |
| --- | --- | --- | --- |
| status | boolean | — | 请求是否成功 |
| code | string | 200(OK) / 403(FORBIDDEN) / 404(NOT_FOUND) / 503(SERVICE_UNAVAILABLE) / 500(WRONG_REQUEST_METHOD) / 20011(UNAUTHORIZED) / 50001(OPERATION_CONFIRM) / 90003(VALIDATE_FAILED) / 90004(UPDATE_FAILED) / 40002(EXPIRE_PROCESS) / 99999(FAILED) | 业务响应码（可选值见枚举列） |
| msg | string | — | 响应消息 |
| info | object(PageContractVO) | — | 业务数据 |
| info.records | array<ContractVO> | — | 当前页数据列表 |
| info.records[].id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.records[].contractName | string | — | 合同名称 |
| info.records[].contractNumber | string | — | 合同编号 |
| info.records[].counterpartyUnit | string | — | 对方单位 |
| info.records[].contractNature | string | RECEIVABLE(RECEIVABLE) / EXPENDITURE(EXPENDITURE) | 合同性质 |
| info.records[].signingDate | string(date) | — | 签署时间，格式 yyyy-MM-dd |
| info.records[].procurementMethod | string | — | 采购方式 |
| info.records[].contractHandlerId | integer(int64) | — | 合同经办人ID |
| info.records[].systemNode | boolean | — | 是否为系统节点 |
| info.records[].taxTotalAmount | number | — | 总金额（含税） |
| info.records[].totalAmount | number | — | 总金额（未税） |
| info.records[].taxRates | array<number> | — | 合同税率集合 |
| info.records[].taxRates[] | number | — | 合同税率集合 |
| info.records[].projectNames | array<string> | — | 合同项目名称集合 |
| info.records[].projectNames[] | string | — | 合同项目名称集合 |
| info.records[].accumulatedRatio | number | — | 完成率 |
| info.records[].updatedAt | string(date-time) | — | 更新时间 |
| info.records[].projectNumbers | array<string> | — | 项目编号集合（合同标的关联项目的项目编号） |
| info.records[].projectNumbers[] | string | — | 项目编号集合（合同标的关联项目的项目编号） |
| info.records[].deptIdList | array<integer(int64)> | — | 所属部门ID集合（合同标的关联项目的责任部门） |
| info.records[].deptIdList[] | integer(int64) | — | 所属部门ID集合（合同标的关联项目的责任部门） |
| info.records[].deptNames | array<string> | — | 所属部门名称集合 |
| info.records[].deptNames[] | string | — | 所属部门名称集合 |
| info.records[].subjectList | array<ContractSubjectVO> | — | 合同标的列表 |
| info.records[].subjectList[].id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.records[].subjectList[].taxAmount | number | — | 含税单价 |
| info.records[].subjectList[].amount | number | — | 含税总额 |
| info.records[].subjectList[].taxRate | number | — | 合同税率 |
| info.records[].subjectList[].subjectContent | string | — | 标的内容 |
| info.records[].subjectList[].projectId | integer(int64) | — | 所属项目ID |
| info.records[].subjectList[].projectName | string | — | 所属项目名称 |
| info.records[].subjectList[].quantity | integer(int32) | — | 数量 |
| info.records[].subjectList[].updatedAt | string(date-time) | — | 更新时间 |
| info.records[].subjectList[].subjectNodeList | array<ContractSubjectNodeVO> | — | 合同节点列表 |
| info.records[].subjectList[].subjectNodeList[].id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.records[].subjectList[].subjectNodeList[].nodeId | integer(int64) | — | 节点ID |
| info.records[].subjectList[].subjectNodeList[].nodeName | string | — | 节点名称 |
| info.records[].subjectList[].subjectNodeList[].plannedDate | string(date) | — | 计划时间，格式 yyyy-MM-dd |
| info.records[].subjectList[].subjectNodeList[].taxNodeAmount | number | — | 节点金额（含税） |
| info.records[].subjectList[].subjectNodeList[].taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.records[].subjectList[].subjectNodeList[].actualCompletionDate | string(date) | — | 实际完成时间，格式 yyyy-MM-dd |
| info.records[].subjectList[].subjectNodeList[].nodeStatus | string | INCOMPLETE(INCOMPLETE) / ADVANCE_RECEIVED(ADVANCE_RECEIVED) / SETTLED(SETTLED) / PENDING_RECEIVABLE(PENDING_RECEIVABLE) / PENDING_INVOICE(PENDING_INVOICE) / PENDING_INVOICE_ADVANCE_RECEIVED(PENDING_INVOICE_ADVANCE_RECEIVED) / ADVANCE_PAYMENT(ADVANCE_PAYMENT) / PENDING_PAYMENT(PENDING_PAYMENT) / PENDING_RECEIPT(PENDING_RECEIPT) / PENDING_RECEIPT_ADVANCE_PAYMENT(PENDING_RECEIPT_ADVANCE_PAYMENT) | 节点状态 |
| info.records[].subjectList[].subjectNodeList[].updatedAt | string(date-time) | — | 更新时间 |
| info.records[].subjectList[].subjectNodeList[].confirmUserId | integer(int64) | — | 确认人ID |
| info.records[].subjectList[].subjectNodeList[].completeNodeInvoice | boolean | — | 是否完成节点发票 |
| info.records[].subjectList[].subjectNodeList[].invoiceTotal | number | — | 发票金额 |
| info.records[].subjectList[].subjectNodeList[].dingCountMap | map<string, object> | — | 钉钉实例计数信息 |
| info.records[].subjectList[].subjectNodeList[].dingCountMap{key}.opaque | integer(int32) | — | — |
| info.records[].subjectList[].subjectNodeList[].dingCountMap{key}.acquire | integer(int32) | — | — |
| info.records[].subjectList[].subjectNodeList[].dingCountMap{key}.andIncrement | integer(int32) | — | — |
| info.records[].subjectList[].subjectNodeList[].dingCountMap{key}.andDecrement | integer(int32) | — | — |
| info.records[].subjectList[].subjectNodeList[].dingCountMap{key}.plain | integer(int32) | — | — |
| info.records[].subjectList[].subjectNodeList[].paymentInfos | array<PaymentInfo> | — | 付款明细 |
| info.records[].subjectList[].subjectNodeList[].paymentInfos[].amount | number | — | — |
| info.records[].subjectList[].subjectNodeList[].paymentInfos[].date | string(date) | — | — |
| info.records[].subjectList[].subjectNodeList[].add | boolean | — | — |
| info.records[].subjectList[].taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.records[].subjectList[].add | boolean | — | — |
| info.records[].taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.records[].add | boolean | — | — |
| info.total | integer(int64) | — | 总记录数 |
| info.size | integer(int64) | — | 每页条数 |
| info.current | integer(int64) | — | 当前页码 |
| info.pages | integer(int64) | — | 总页数 |


> 文档中已过滤 Springdoc 暴露的框架内部字段（`orders`、`optimizeCountSql`、`searchCount`、`optimizeJoinOfCountSql`、`maxLimit`、`countId`）及 `writeOnly` 属性；含分页对象的接口保留 `records` / `total` / `size` / `current` / `pages` 等业务分页字段。

> 点号 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 对应 `components.schemas` 中的结构名。
