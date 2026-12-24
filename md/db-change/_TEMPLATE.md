# 数据库变更说明 · <主题>

> 变更类型：新增表 / 新增字段 / 修改字段 / 删除字段 / 索引约束 / 数据迁移
> 关联 SQL 脚本：`doc/sql/<name>.sql`
> 涉及模块：`space-fusion-biz-ops` / `space-fusion-basic` / ...

---

## 一、改了什么

### 1.1 表级动作

| 动作 | 表名 | 说明 |
|---|---|---|
| 新增 / 修改 / 删除 / 重命名 | `b_xxx` | |

### 1.2 字段级变更（无则写「无」）

| 表名 | 字段名 | 变更前 | 变更后 | 说明 |
|---|---|---|---|---|
| `b_xxx` | `xxx_name` | `varchar(50)` | `varchar(120)` | 长度不足 |

> 变更前/变更后请写全：类型、长度、可空、默认值、主键/唯一/外键/索引。

---

## 二、需要执行的 SQL

> 按执行顺序编号，语句可直接复制执行；与 `doc/sql/<name>.sql` 内容保持一致。

```sql
-- 步骤 1：<一句话说明>
ALTER TABLE b_xxx ADD COLUMN xxx_name varchar(120);

-- 步骤 2：<一句话说明>
CREATE INDEX idx_b_xxx_xxx_name ON b_xxx (xxx_name);
```

### 2.1 回滚脚本

```sql
-- 回滚：<一句话说明>
ALTER TABLE b_xxx DROP COLUMN xxx_name;
```

---

## 三、影响范围

- 受影响的接口 / 服务：
- 兼容性：新增字段是否可空 / 有无默认值 / 是否需要历史数据回填
- 上下游影响：
- 灰度与回滚注意事项：
