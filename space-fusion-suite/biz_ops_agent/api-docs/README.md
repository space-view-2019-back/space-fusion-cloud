# 查询类 API 文档

- 数据来源：`http://10.67.206.11:32101/space-fusion-biz-ops/v3/api-docs`（space-fusion-biz-ops API Documentation，OpenAPI 3.0.1，版本 v1.0.0）
- 服务基础路径：`/space-fusion-biz-ops`；当前环境完整前缀：`http://10.67.206.11:32101/space-fusion-biz-ops`
- 原始文档快照：`.codebuddy/api-docs-raw.json`
- 筛选口径：仅保留只读/查询类接口（分页列表、详情、列表查询）；`select` 下拉列表接口，`data-version`、`dingProcess`、`receivable-scheme`、`revenue-scheme`、`budgetConfig`、`budget-scheme` 模块接口，`customDict` 模块中除 `/customDict/listByLabel` 外的接口，以及新增、修改、删除、回调、节点操作等写操作均不在本目录内。共 7 个接口，每个接口一个独立文件。

## 接口清单

| 序号 | 接口名称 | 方法 | 路径 | 文档 |
| --- | --- | --- | --- | --- |
| 1 | 分页查询项目列表 | `POST` | `/space-fusion-biz-ops/project/pageQuery` | [project-pageQuery.md](project-pageQuery.md) |
| 2 | 查询项目详情 | `POST` | `/space-fusion-biz-ops/project/detail` | [project-detail.md](project-detail.md) |
| 3 | 模型-合同计划列表查询 | `POST` | `/space-fusion-biz-ops/model/contractPlanList` | [model-contractPlanList.md](model-contractPlanList.md) |
| 4 | 按标签查询自定义字典列表 | `POST` | `/space-fusion-biz-ops/customDict/listByLabel` | [customDict-listByLabel.md](customDict-listByLabel.md) |
| 5 | 分页查询合同列表 | `POST` | `/space-fusion-biz-ops/contract/page` | [contract-page.md](contract-page.md) |
| 6 | 获取合同节点详情 | `POST` | `/space-fusion-biz-ops/contract/node/detail` | [contract-node-detail.md](contract-node-detail.md) |
| 7 | 获取合同详情 | `POST` | `/space-fusion-biz-ops/contract/detail` | [contract-detail.md](contract-detail.md) |


## 通用约定

1. 查询接口共 7 个，均为 `POST`。另有 1 个接口无请求体，仅通过 URL query 参数传参；请求体 Content-Type 为 `application/json`，响应均为 JSON（OpenAPI 中 Content-Type 声明为 `*/*`）。
2. 响应统一使用 `CommonResponse<T>` 包装：`status`（boolean，成功标志）、`code`（string 枚举，见各文档枚举列）、`msg`（string，消息）、`info`（T，业务数据）。业务数据随接口不同为分页对象、单个对象、Map 或字符串等基础类型。
3. 分页对象出参主要字段：`records`（当前页数据数组）、`total`（总条数）、`size`（每页条数）、`current`（当前页）、`pages`（总页数）。
4. 字段路径中 `.` 表示对象层级，`[]` 表示数组元素，`{key}` 表示 Map 的键；`object(Xxx)` / `array<Xxx>` 指向 OpenAPI `components.schemas` 中的结构。
5. 必填性：以 schema 的 `required` 声明（由服务端校验注解生成）为准；未声明 `required` 的字段，按说明中的"必填"字样补充标注（"非必填"/"选填"/"可选"视为否），其余为"否"；实际校验以服务端为准。
6. 原始文档未提供 `summary` 的接口，其名称按路径与出入参结构整理，并在对应文档中注明。
7. 分页查询 DTO / 分页响应 VO 均继承 MyBatis-Plus `Page<T>`，原始 OpenAPI 会暴露框架内部字段。文档统一过滤 `orders` / `optimizeCountSql` / `searchCount` / `optimizeJoinOfCountSql` / `maxLimit` / `countId` 及 `writeOnly` 属性；请求体额外过滤仅用于响应的 `records` / `total` / `pages`，保留分页入参 `size` / `current` 与响应分页字段 `records` / `total` / `size` / `current` / `pages`。
8. `status` / `code` / `msg` / `info` 及分页字段的中文说明，为按 `CommonResponse` / MyBatis-Plus `Page` 通用封装补充的语义（原始 OpenAPI 未提供这些字段的 description）；原始文档同样未对 URL query 参数提供说明。
9. 少量 Java 集合/原子类方法被 Springdoc 误识别为字段（如 `add`、`opaque`、`andIncrement`），文档按原始定义保留，实际响应字段以服务端 JSON 为准。
