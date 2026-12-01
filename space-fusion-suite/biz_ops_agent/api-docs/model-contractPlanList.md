# 模型-合同计划列表查询

> 注：OpenAPI 未提供 summary，接口名称依据路径与出入参结构整理。

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 模型-合同计划列表查询 |
| 请求方法 | `POST` |
| 接口路径 | `/space-fusion-biz-ops/model/contractPlanList` |
| OpenAPI path | `/model/contractPlanList` |
| operationId | `ModelController_contractPlanList` |
| 所属模块(tag) | `model-controller` |
| 接口说明 | （OpenAPI 未提供描述） |
| 请求 Content-Type | `application/json` |
| 响应 Content-Type | `*/*` |
| 数据来源 | http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs（space-fusion-biz-ops API Documentation v1.0.0） |


## 入参（请求参数）

### 请求体 `application/json`（必填）

请求体结构：`QueryModelSelectVO`（object(QueryModelSelectVO)）

| 参数路径 | 类型 | 必填 | 枚举值 | 说明 |
| --- | --- | --- | --- | --- |
| planType | string | 否 | — | — |
| modelIds | array<integer> | 是 | — | — |
| modelIds[] | integer(int64) | — | — | — |


> 必填判定：以 schema 的 `required` 声明为准；未声明的字段按说明中的"必填"字样标注（"非必填"/"选填"/"可选"视为否），其余为"否"。数组元素行（以 `[]` 结尾）的必填列标记为 `—`。

## 出参（响应参数）

### HTTP 200 OK

响应体结构：`CommonResponseMapLongListContractPlanVO`（Content-Type `*/*`）

| 字段路径 | 类型 | 枚举值 | 说明 |
| --- | --- | --- | --- |
| status | boolean | — | 请求是否成功 |
| code | string | 200(OK) / 403(FORBIDDEN) / 404(NOT_FOUND) / 503(SERVICE_UNAVAILABLE) / 500(WRONG_REQUEST_METHOD) / 20011(UNAUTHORIZED) / 50001(OPERATION_CONFIRM) / 90003(VALIDATE_FAILED) / 90004(UPDATE_FAILED) / 40002(EXPIRE_PROCESS) / 99999(FAILED) | 业务响应码（可选值见枚举列） |
| msg | string | — | 响应消息 |
| info | map<string, array<ContractPlanVO>> | — | 业务数据 |
| info{key}[].id | integer(int64) | — | — |
| info{key}[].modelId | integer(int64) | — | — |
| info{key}[].planContent | string | — | — |
| info{key}[].endDate | string(date) | — | — |
| info{key}[].completeEndDate | string(date) | — | — |
| info{key}[].responsiblePersonUser | string | — | — |
| info{key}[].responsiblePersonId | integer(int64) | — | — |
| info{key}[].fileHistoryList | array<string> | — | — |
| info{key}[].fileHistoryList[] | string | — | — |


> 文档中已过滤 Springdoc 暴露的框架内部字段（`orders`、`optimizeCountSql`、`searchCount`、`optimizeJoinOfCountSql`、`maxLimit`、`countId`）及 `writeOnly` 属性；含分页对象的接口保留 `records` / `total` / `size` / `current` / `pages` 等业务分页字段。

> 点号 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 对应 `components.schemas` 中的结构名。
