# 查询项目详情

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询项目详情 |
| 请求方法 | `POST` |
| 接口路径 | `/space-fusion-biz-ops/project/detail` |
| OpenAPI path | `/project/detail` |
| operationId | `ProjectController_detail` |
| 所属模块(tag) | `projectController` |
| 接口说明 | 根据项目ID查询项目详情 |
| 请求 Content-Type | `application/json` |
| 响应 Content-Type | `*/*` |
| 数据来源 | http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs（space-fusion-biz-ops API Documentation v1.0.0） |


## 入参（请求参数）

### 请求体 `application/json`（必填）

请求体结构：`ProjectDetailRequestDTO`（object(ProjectDetailRequestDTO)）；项目详情查询请求DTO

| 参数路径 | 类型 | 必填 | 枚举值 | 说明 |
| --- | --- | --- | --- | --- |
| projectId | integer(int64) | 是 | — | 项目ID，必填；待查询项目的唯一标识 |


> 必填判定：以 schema 的 `required` 声明为准；未声明的字段按说明中的"必填"字样标注（"非必填"/"选填"/"可选"视为否），其余为"否"。数组元素行（以 `[]` 结尾）的必填列标记为 `—`。

## 出参（响应参数）

### HTTP 200 OK

响应体结构：`CommonResponseProjectVO`（Content-Type `*/*`）

| 字段路径 | 类型 | 枚举值 | 说明 |
| --- | --- | --- | --- |
| status | boolean | — | 请求是否成功 |
| code | string | 200(OK) / 403(FORBIDDEN) / 404(NOT_FOUND) / 503(SERVICE_UNAVAILABLE) / 500(WRONG_REQUEST_METHOD) / 20011(UNAUTHORIZED) / 50001(OPERATION_CONFIRM) / 90003(VALIDATE_FAILED) / 90004(UPDATE_FAILED) / 40002(EXPIRE_PROCESS) / 99999(FAILED) | 业务响应码（可选值见枚举列） |
| msg | string | — | 响应消息 |
| info | object(ProjectVO) | — | 项目详情VO |
| info.id | integer(int64) | — | 项目ID |
| info.creationDate | string(date) | — | 日期，必填；单据或立项记录的填报日期 |
| info.projectName | string | — | 项目名称，必填；项目全称，用于立项与合同对应 |
| info.projectNumber | string | — | 项目编号，必填；全系统唯一，作为财经侧项目对照键 |
| info.businessType | string | 1(AEROSPACE_TECH_CIVIL) | 业务类型，必填；枚举：1-航天技术应用-民品 |
| info.projectTypeAttr | string | 1(OTHER) / 2(RESEARCH) / 3(TECH_TRANSFORMATION) | 项目类型属性，必填；枚举：1-其他，2-研发，3-技改 |
| info.establishmentBasis | string | — | 立项依据，必填；项目立项所依据的合同、批复或任务书 |
| info.taskSourceList | array<string> | — | 任务来源，必填；委托方或需求提出方，可多个 |
| info.taskSourceList[] | string | — | 任务来源，必填；委托方或需求提出方，可多个 |
| info.undertakingUnit | string | — | 承研单位，必填；实际承担研制任务的单位 |
| info.projectLeaderId | integer(int64) | — | 项目负责人人员ID，必填 |
| info.projectLeaderName | string | — | 项目负责人姓名 |
| info.fundingChannel | string | — | 经费渠道，必填；经费的出资方向或渠道 |
| info.budgetEstimate | number | — | 经费概算（万元），必填；项目立项批准的预算总额 |
| info.estimatedTotalCost | number | — | 预计总成本（万元），必填；测算的项目总成本 |
| info.reservedCost | number | — | 预留费用（万元），必填；人工修正后的生效值 |
| info.reservedCostCalc | number | — | 预留费用（万元）系统计算值 |
| info.devStartDate | string(date) | — | 研制开始时间，必填；须 ≤ 研制结束时间 |
| info.devEndDate | string(date) | — | 研制结束时间，必填；须 ≥ 研制开始时间 |
| info.devDurationDays | integer(int32) | — | 时长（天），必填；人工修正后的生效值 |
| info.devDurationDaysCalc | integer(int32) | — | 时长（天）系统计算值 |
| info.deliverables | string | — | 交付物，必填；需向委托方交付的成果或服务 |
| info.startTime | string(date) | — | 项目启动时间，非必填；默认取研制开始时间 |
| info.projectCategory | string | 1(TECHNICAL_SERVICE) / 2(PRODUCT_SALES) | 项目类别，必填；枚举：1-技术服务，2-产品销售 |
| info.schedulePlan | string | — | 进度安排，非必填；关键交付节点与质量保障约定 |
| info.otherNotes | string | — | 其他需要说明的事项，非必填；特殊约定、风险提示等补充说明 |
| info.attachmentList | array<AttachmentVO> | — | 附件明细，非必填；多附件，与项目编号关联留痕 |
| info.attachmentList[].id | integer(int64) | — | 附件ID |
| info.attachmentList[].fileName | string | — | 文件名 |
| info.attachmentList[].fileUrl | string | — | 文件访问地址 |
| info.attachmentList[].fileSize | integer(int64) | — | 文件大小（字节） |
| info.projectType | string | 1(DEVELOPMENT) / 2(ESTABLISHED) | 项目类型，必填；枚举：1-开拓项目，2-立项项目 |
| info.fromSync | boolean | — | 是否来源于同步数据 |
| info.createdAt | string(date-time) | — | 创建时间 |
| info.createdBy | integer(int64) | — | 创建人ID |
| info.createdByName | string | — | 创建人姓名 |
| info.updatedAt | string(date-time) | — | 更新时间 |
| info.updatedBy | integer(int64) | — | 更新人ID |
| info.updatedByName | string | — | 更新人姓名 |


> 文档中已过滤 Springdoc 暴露的框架内部字段（`orders`、`optimizeCountSql`、`searchCount`、`optimizeJoinOfCountSql`、`maxLimit`、`countId`）及 `writeOnly` 属性；含分页对象的接口保留 `records` / `total` / `size` / `current` / `pages` 等业务分页字段。

> 点号 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 对应 `components.schemas` 中的结构名。
