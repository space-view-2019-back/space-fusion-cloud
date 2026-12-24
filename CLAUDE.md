# space-fusion-cloud 项目 AI 协作规约

> 本文件由 Claude Code 在每次会话自动加载。改动本仓库代码前请先阅读。

## 1. 数据库变更文档（强制）

**触发条件**：本次改动涉及数据库表的新增/修改/删除，或表中字段的新增/修改/删除（含类型、长度、可空、默认值、约束、索引），或涉及 `doc/sql/` 下的 DDL/DML 脚本、`*/model/entity/*.java` 实体类的字段增删。

**必须动作**：在 `md/db-change/` 下新建一个 `<主题>.md`，并在**同一次 commit** 中提交它。

**文档必须写清两件事（缺一不可）**：

1. **改了什么** —— 逐项列出：涉及表名、字段名、变更前 → 变更后（类型/长度/可空/默认值/约束/索引），以及表级动作（建表/删表/改名）。无字段级变更时也要写明表级动作。
2. **需要执行的 SQL** —— 可直接执行的完整语句，按执行顺序编号，并注明来源脚本路径（`doc/sql/xxx.sql`）；同时给出回滚脚本。

模板：`md/db-change/_TEMPLATE.md`

**提交后自动归档**（`.githooks/post-commit`）：

- 归档目录：`md/db-change-archive/`
- 文件名：`YYYY-MM-DD - <commit title>.md`（Windows 非法字符自动替换，ASCII 冒号转全角）
- 归档通过 `git commit --amend` 完成，提交结束后仓库保持干净

**漏写提示**（`.githooks/pre-commit`）：若本次提交含 DDL/实体字段变更却没有变更说明文档，提交时打印醒目提醒——**仅提示，不阻断**。

## 2. 约定

- SQL 脚本统一放 `doc/sql/`，命名用小写下划线（如 `contract_node_receipt.sql`）；生产执行汇总脚本按 `release_<yyyyMMdd>_prod_release.sql` 命名。
- 实体类放在各模块的 `*/model/entity/`，类名 `B`/`R`/`D` 前缀对应表名前缀。
- 提交信息沿用仓库既有风格：`feat：` / `fix：` + 编号要点（中文全角冒号）。
