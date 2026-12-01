# 分页查询项目列表

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 分页查询项目列表 |
| 请求方法 | `POST` |
| 接口路径 | `/space-fusion-biz-ops/project/pageQuery` |
| OpenAPI path | `/project/pageQuery` |
| operationId | `ProjectController_pageQuery` |
| 所属模块(tag) | `projectController` |
| 接口说明 | 按查询条件分页查询项目列表 |
| 请求 Content-Type | `application/json` |
| 响应 Content-Type | `*/*` |
| 数据来源 | http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs（space-fusion-biz-ops API Documentation v1.0.0） |


## 入参（请求参数）

### 请求体 `application/json`（必填）

请求体结构：`ProjectPageQueryDTO`（object(ProjectPageQueryDTO)）；项目分页查询DTO

| 参数路径 | 类型 | 必填 | 枚举值 | 说明 |
| --- | --- | --- | --- | --- |
| size | integer(int64) | 否 | — | 每页条数 |
| current | integer(int64) | 否 | — | 当前页码 |
| projectQuery | string | 否 | — | 关键字，非必填；按项目名称、项目编号模糊匹配 |
| projectType | string | 否 | 1(DEVELOPMENT) / 2(ESTABLISHED) | 项目类型，非必填；枚举：1-开拓项目，2-立项项目 |
| businessType | string | 否 | 1(AEROSPACE_TECH_CIVIL) | 业务类型，非必填；枚举：1-航天技术应用-民品 |
| projectTypeAttr | string | 否 | 1(OTHER) / 2(RESEARCH) / 3(TECH_TRANSFORMATION) | 项目类型属性，非必填；枚举：1-其他，2-研发，3-技改 |
| projectCategory | string | 否 | 1(TECHNICAL_SERVICE) / 2(PRODUCT_SALES) | 项目类别，非必填；枚举：1-技术服务，2-产品销售 |
| fundingChannel | string | 否 | — | 经费渠道，非必填；精确匹配 |
| projectLeaderId | integer(int64) | 否 | — | 项目负责人人员ID，非必填；精确匹配 |


> 分页入参为 `size`（每页条数）、`current`（当前页）。原始 DTO 继承 MyBatis-Plus `Page<T>`，已过滤框架内部字段 `orders` / `optimizeCountSql` / `searchCount` / `optimizeJoinOfCountSql` / `maxLimit` / `countId`，以及仅用于响应的 `records` / `total` / `pages`；业务查询条件字段全部保留。

> 必填判定：以 schema 的 `required` 声明为准；未声明的字段按说明中的"必填"字样标注（"非必填"/"选填"/"可选"视为否），其余为"否"。数组元素行（以 `[]` 结尾）的必填列标记为 `—`。

## 出参（响应参数）

### HTTP 200 OK

响应体结构：`CommonResponsePageProjectPageVO`（Content-Type `*/*`）

| 字段路径 | 类型 | 枚举值 | 说明 |
| --- | --- | --- | --- |
| status | boolean | — | 请求是否成功 |
| code | string | 200(OK) / 403(FORBIDDEN) / 404(NOT_FOUND) / 503(SERVICE_UNAVAILABLE) / 500(WRONG_REQUEST_METHOD) / 20011(UNAUTHORIZED) / 50001(OPERATION_CONFIRM) / 90003(VALIDATE_FAILED) / 90004(UPDATE_FAILED) / 40002(EXPIRE_PROCESS) / 99999(FAILED) | 业务响应码（可选值见枚举列） |
| msg | string | — | 响应消息 |
| info | object(PageProjectPageVO) | — | 业务数据 |
| info.records | array<ProjectPageVO> | — | 当前页数据列表 |
| info.records[].id | integer(int64) | — | 项目ID |
| info.records[].creationDate | string(date) | — | 日期，必填；填报日期 |
| info.records[].projectName | string | — | 项目名称，必填；项目全称 |
| info.records[].projectNumber | string | — | 项目编号，必填；全系统唯一 |
| info.records[].businessType | string | 1(AEROSPACE_TECH_CIVIL) | 业务类型，必填；枚举：1-航天技术应用-民品 |
| info.records[].projectTypeAttr | string | 1(OTHER) / 2(RESEARCH) / 3(TECH_TRANSFORMATION) | 项目类型属性，必填；枚举：1-其他，2-研发，3-技改 |
| info.records[].taskSourceList | array<string> | — | 任务来源，必填；委托方或需求提出方，可多个 |
| info.records[].taskSourceList[] | string | — | 任务来源，必填；委托方或需求提出方，可多个 |
| info.records[].undertakingUnit | string | — | 承研单位，必填；实际承担研制任务的单位 |
| info.records[].projectLeaderId | integer(int64) | — | 项目负责人人员ID，必填 |
| info.records[].projectLeaderName | string | — | 项目负责人姓名 |
| info.records[].fundingChannel | string | — | 经费渠道，必填；经费的出资方向或渠道 |
| info.records[].budgetEstimate | number | — | 经费概算（万元），必填；项目立项批准的预算总额 |
| info.records[].estimatedTotalCost | number | — | 预计总成本（万元），必填；测算的项目总成本 |
| info.records[].devStartDate | string(date) | — | 研制开始时间，必填；须 ≤ 研制结束时间 |
| info.records[].devEndDate | string(date) | — | 研制结束时间，必填；须 ≥ 研制开始时间 |
| info.records[].devDurationDays | integer(int32) | — | 时长（天），必填；研制周期自然天数 |
| info.records[].startTime | string(date) | — | 项目启动时间，非必填；默认取研制开始时间 |
| info.records[].projectCategory | string | 1(TECHNICAL_SERVICE) / 2(PRODUCT_SALES) | 项目类别，必填；枚举：1-技术服务，2-产品销售 |
| info.records[].projectType | string | 1(DEVELOPMENT) / 2(ESTABLISHED) | 项目类型，必填；枚举：1-开拓项目，2-立项项目 |
| info.records[].createdAt | string(date-time) | — | 创建时间 |
| info.records[].updatedAt | string(date-time) | — | 更新时间 |
| info.records[].fromSync | boolean | — | 是否来源于同步数据 |
| info.records[].processId | integer(int64) | — | 流程ID |
| info.records[].versionId | integer(int64) | — | 版本ID |
| info.records[].processStatus | string | 0(REVOKED) / 1(UN_START) / 2(IN_PROGRESS) / 3(REJECTED) / 4(COMPLETED) | 审批状态 |
| info.records[].processLock | boolean | — | 流程锁定 |
| info.total | integer(int64) | — | 总记录数 |
| info.size | integer(int64) | — | 每页条数 |
| info.current | integer(int64) | — | 当前页码 |
| info.pages | integer(int64) | — | 总页数 |


> 文档中已过滤 Springdoc 暴露的框架内部字段（`orders`、`optimizeCountSql`、`searchCount`、`optimizeJoinOfCountSql`、`maxLimit`、`countId`）及 `writeOnly` 属性；含分页对象的接口保留 `records` / `total` / `size` / `current` / `pages` 等业务分页字段。

> 点号 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 对应 `components.schemas` 中的结构名。
