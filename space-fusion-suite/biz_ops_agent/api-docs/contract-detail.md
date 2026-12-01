# 获取合同详情

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 获取合同详情 |
| 请求方法 | `POST` |
| 接口路径 | `/space-fusion-biz-ops/contract/detail` |
| OpenAPI path | `/contract/detail` |
| operationId | `ContractController_getContractDetail` |
| 所属模块(tag) | `contractController` |
| 接口说明 | 根据合同ID查询合同详情 |
| 请求 Content-Type | `application/json` |
| 响应 Content-Type | `*/*` |
| 数据来源 | http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs（space-fusion-biz-ops API Documentation v1.0.0） |


## 入参（请求参数）

### 请求体 `application/json`（必填）

请求体结构：`ContractDetailQueryDTO`（object(ContractDetailQueryDTO)）；合同详情查询DTO

| 参数路径 | 类型 | 必填 | 枚举值 | 说明 |
| --- | --- | --- | --- | --- |
| contractId | integer(int64) | 是 | — | 合同ID，必填 |


> 必填判定：以 schema 的 `required` 声明为准；未声明的字段按说明中的"必填"字样标注（"非必填"/"选填"/"可选"视为否），其余为"否"。数组元素行（以 `[]` 结尾）的必填列标记为 `—`。

## 出参（响应参数）

### HTTP 200 OK

响应体结构：`CommonResponseContractVO`（Content-Type `*/*`）

| 字段路径 | 类型 | 枚举值 | 说明 |
| --- | --- | --- | --- |
| status | boolean | — | 请求是否成功 |
| code | string | 200(OK) / 403(FORBIDDEN) / 404(NOT_FOUND) / 503(SERVICE_UNAVAILABLE) / 500(WRONG_REQUEST_METHOD) / 20011(UNAUTHORIZED) / 50001(OPERATION_CONFIRM) / 90003(VALIDATE_FAILED) / 90004(UPDATE_FAILED) / 40002(EXPIRE_PROCESS) / 99999(FAILED) | 业务响应码（可选值见枚举列） |
| msg | string | — | 响应消息 |
| info | object(ContractVO) | — | 合同信息VO |
| info.id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.contractName | string | — | 合同名称 |
| info.contractNumber | string | — | 合同编号 |
| info.counterpartyUnit | string | — | 对方单位 |
| info.contractNature | string | RECEIVABLE(RECEIVABLE) / EXPENDITURE(EXPENDITURE) | 合同性质 |
| info.signingDate | string(date) | — | 签署时间，格式 yyyy-MM-dd |
| info.procurementMethod | string | — | 采购方式 |
| info.contractHandlerId | integer(int64) | — | 合同经办人ID |
| info.systemNode | boolean | — | 是否为系统节点 |
| info.taxTotalAmount | number | — | 总金额（含税） |
| info.totalAmount | number | — | 总金额（未税） |
| info.taxRates | array<number> | — | 合同税率集合 |
| info.taxRates[] | number | — | 合同税率集合 |
| info.projectNames | array<string> | — | 合同项目名称集合 |
| info.projectNames[] | string | — | 合同项目名称集合 |
| info.accumulatedRatio | number | — | 完成率 |
| info.updatedAt | string(date-time) | — | 更新时间 |
| info.subjectList | array<ContractSubjectVO> | — | 合同标的列表 |
| info.subjectList[].id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.subjectList[].taxAmount | number | — | 含税单价 |
| info.subjectList[].amount | number | — | 含税总额 |
| info.subjectList[].taxRate | number | — | 合同税率 |
| info.subjectList[].subjectContent | string | — | 标的内容 |
| info.subjectList[].projectId | integer(int64) | — | 所属项目ID |
| info.subjectList[].projectName | string | — | 所属项目名称 |
| info.subjectList[].quantity | integer(int32) | — | 数量 |
| info.subjectList[].updatedAt | string(date-time) | — | 更新时间 |
| info.subjectList[].subjectNodeList | array<ContractSubjectNodeVO> | — | 合同节点列表 |
| info.subjectList[].subjectNodeList[].id | integer(int64) | — | 数据ID，新增时不传，修改时必填 |
| info.subjectList[].subjectNodeList[].nodeId | integer(int64) | — | 节点ID |
| info.subjectList[].subjectNodeList[].nodeName | string | — | 节点名称 |
| info.subjectList[].subjectNodeList[].plannedDate | string(date) | — | 计划时间，格式 yyyy-MM-dd |
| info.subjectList[].subjectNodeList[].taxNodeAmount | number | — | 节点金额（含税） |
| info.subjectList[].subjectNodeList[].taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.subjectList[].subjectNodeList[].actualCompletionDate | string(date) | — | 实际完成时间，格式 yyyy-MM-dd |
| info.subjectList[].subjectNodeList[].nodeStatus | string | INCOMPLETE(INCOMPLETE) / ADVANCE_RECEIVED(ADVANCE_RECEIVED) / SETTLED(SETTLED) / PENDING_RECEIVABLE(PENDING_RECEIVABLE) / PENDING_INVOICE(PENDING_INVOICE) / PENDING_INVOICE_ADVANCE_RECEIVED(PENDING_INVOICE_ADVANCE_RECEIVED) / ADVANCE_PAYMENT(ADVANCE_PAYMENT) / PENDING_PAYMENT(PENDING_PAYMENT) / PENDING_RECEIPT(PENDING_RECEIPT) / PENDING_RECEIPT_ADVANCE_PAYMENT(PENDING_RECEIPT_ADVANCE_PAYMENT) | 节点状态 |
| info.subjectList[].subjectNodeList[].updatedAt | string(date-time) | — | 更新时间 |
| info.subjectList[].subjectNodeList[].confirmUserId | integer(int64) | — | 确认人ID |
| info.subjectList[].subjectNodeList[].completeNodeInvoice | boolean | — | 是否完成节点发票 |
| info.subjectList[].subjectNodeList[].invoiceTotal | number | — | 发票金额 |
| info.subjectList[].subjectNodeList[].dingCountMap | map<string, object> | — | 钉钉实例计数信息 |
| info.subjectList[].subjectNodeList[].dingCountMap{key}.opaque | integer(int32) | — | — |
| info.subjectList[].subjectNodeList[].dingCountMap{key}.acquire | integer(int32) | — | — |
| info.subjectList[].subjectNodeList[].dingCountMap{key}.andIncrement | integer(int32) | — | — |
| info.subjectList[].subjectNodeList[].dingCountMap{key}.andDecrement | integer(int32) | — | — |
| info.subjectList[].subjectNodeList[].dingCountMap{key}.plain | integer(int32) | — | — |
| info.subjectList[].subjectNodeList[].paymentInfos | array<PaymentInfo> | — | 付款明细 |
| info.subjectList[].subjectNodeList[].paymentInfos[].amount | number | — | — |
| info.subjectList[].subjectNodeList[].paymentInfos[].date | string(date) | — | — |
| info.subjectList[].subjectNodeList[].add | boolean | — | — |
| info.subjectList[].taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.subjectList[].add | boolean | — | — |
| info.taxValidNodeAmount | number | — | 节点确认金额（含税） |
| info.add | boolean | — | — |


> 文档中已过滤 Springdoc 暴露的框架内部字段（`orders`、`optimizeCountSql`、`searchCount`、`optimizeJoinOfCountSql`、`maxLimit`、`countId`）及 `writeOnly` 属性；含分页对象的接口保留 `records` / `total` / `size` / `current` / `pages` 等业务分页字段。

> 点号 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 对应 `components.schemas` 中的结构名。
