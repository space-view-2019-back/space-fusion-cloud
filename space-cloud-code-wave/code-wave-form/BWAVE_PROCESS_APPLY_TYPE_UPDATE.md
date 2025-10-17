# BWaveProcess 审批类型功能更新说明

## 更新概述

根据您的需求，我已经为 `BWaveProcess` 流程系统添加了审批类型功能，支持与签、或签、依次审批和抄送节点四种审批方式。

## 主要更新内容

### 1. 新增审批类型枚举 (ApplyTypeEnum)

```java
public enum ApplyTypeEnum {
    /**
     * 0 - 会签（与签）
     * 所有审批人同意才通过
     */
    AND_APPLY(0, "与签"),

    /**
     * 1 - 或签
     * 其中一名审批人拒绝或拒绝即可
     */
    OR_APPLY(1, "或签"),

    /**
     * 2 - 抄送节点
     * 仅用于通知，不需要审批
     */
    NOTIFIER(2, "抄送节点"),

    /**
     * 3 - 依次审批
     * 按顺序依次审批（默认）
     */
    SEQUENTIAL_APPLY(3, "依次审批");
}
```

### 2. 更新实体类 (BWaveProcessNode)

在 `BWaveProcessNode` 实体类中添加了 `apply_type` 字段：

```java
/**
 * 审批方式类型
 * 0-与签, 1-或签, 2-抄送节点, 3-依次审批
 */
@TableField("apply_type")
private ApplyTypeEnum applyType;
```

### 3. 更新转换器逻辑 (DingTalkProcessConverter)

重写了 `convertToProcessNodes` 方法，实现了以下逻辑：

#### 3.1 审批方式判断规则

- **抄送节点** (`NOTIFIER`): 直接设置为抄送节点类型
- **开始节点** (`START`): 默认为依次审批
- **审批节点** (`APPROVER`): 根据 `actType` 判断：
  - `actType = null`: 默认为依次审批
  - `actType = "and"`: 与签
  - `actType = "or"`: 或签
  - `actType = "default"`: 依次审批

#### 3.2 节点记录生成规则

- **与签/或签**: 为每个用户生成一个节点记录，使用相同的 `sequence`
- **依次审批/抄送节点**: 只生成一个节点记录，取第一个用户ID

### 4. 数据库表结构更新

添加了 `apply_type` 字段到 `b_wave_process_node` 表：

```sql
-- 添加 apply_type 字段
ALTER TABLE b_wave_process_node ADD COLUMN apply_type int4;

-- 添加字段注释
COMMENT ON COLUMN b_wave_process_node.apply_type IS '审批方式类型：0-与签, 1-或签, 2-抄送节点, 3-依次审批';

-- 创建索引
CREATE INDEX idx_b_wave_process_node_apply_type ON b_wave_process_node(apply_type);
CREATE INDEX idx_b_wave_process_node_sequence_apply_type ON b_wave_process_node(process_id, sequence, apply_type);
```

## 使用示例

### 前端数据格式

```json
{
    "systemId": 123456,
    "processVersionId": 789012,
    "title": "测试流程",
    "refInfo": "{\"formData\": {...}}",
    "cardData": "{\"cardInfo\": {...}}",
    "processNodeConfigList": [
        {
            "type": "start",
            "name": "发起人",
            "nodeId": "995464605990",
            "prevId": null,
            "properties": {
                "userList": ["1899634017801170946"]
            },
            "condition": null
        },
        {
            "type": "approver",
            "name": "审批节点-与签",
            "nodeId": "949521486871",
            "prevId": "995464605990",
            "properties": {
                "commonApprover": "specifiedMember",
                "userList": ["1899634017801170946", "1899634017801170947", "1899634017801170948"],
                "approvalType": "MANUAL",
                "actType": "and"
            },
            "condition": null
        },
        {
            "type": "approver",
            "name": "审批节点-或签",
            "nodeId": "424650840468",
            "prevId": "949521486871",
            "properties": {
                "commonApprover": "specifiedMember",
                "userList": ["1899634017801170949", "1899634017801170950"],
                "approvalType": "MANUAL",
                "actType": "or"
            },
            "condition": null
        },
        {
            "type": "notifier",
            "name": "抄送节点",
            "nodeId": "123456789012",
            "prevId": "424650840468",
            "properties": {
                "userList": ["1899634017801170951"]
            },
            "condition": null
        }
    ]
}
```

### 生成的数据库记录

#### 与签节点 (actType = "and")
会为每个用户生成一个记录，`sequence` 相同：

| id | process_id | sequence | user_id | apply_type | cache_node_id |
|----|------------|----------|---------|------------|---------------|
| 1  | 123        | 2        | 1899634017801170946 | 0 (与签) | 949521486871 |
| 2  | 123        | 2        | 1899634017801170947 | 0 (与签) | 949521486871 |
| 3  | 123        | 2        | 1899634017801170948 | 0 (与签) | 949521486871 |

#### 或签节点 (actType = "or")
会为每个用户生成一个记录，`sequence` 相同：

| id | process_id | sequence | user_id | apply_type | cache_node_id |
|----|------------|----------|---------|------------|---------------|
| 4  | 123        | 3        | 1899634017801170949 | 1 (或签) | 424650840468 |
| 5  | 123        | 3        | 1899634017801170950 | 1 (或签) | 424650840468 |

#### 抄送节点 (type = "notifier")
只生成一个记录：

| id | process_id | sequence | user_id | apply_type | cache_node_id |
|----|------------|----------|---------|------------|---------------|
| 6  | 123        | 4        | 1899634017801170951 | 2 (抄送) | 123456789012 |

## 审批逻辑说明

### 1. 与签 (AND_APPLY)
- 所有审批人都需要审批
- 只有所有审批人都同意，该节点才算通过
- 任意一个审批人拒绝，该节点就拒绝

### 2. 或签 (OR_APPLY)
- 任意一个审批人审批即可
- 任意一个审批人同意，该节点就算通过
- 任意一个审批人拒绝，该节点就拒绝

### 3. 依次审批 (SEQUENTIAL_APPLY)
- 按顺序依次审批
- 只有当前审批人审批完成后，才能流转到下一个审批人

### 4. 抄送节点 (NOTIFIER)
- 仅用于通知，不需要审批
- 自动通过，不影响流程流转

## 查询示例

### 查询某个流程的所有节点
```sql
SELECT * FROM b_wave_process_node 
WHERE process_id = ? 
ORDER BY sequence, id;
```

### 查询某个序号的与签节点
```sql
SELECT * FROM b_wave_process_node 
WHERE process_id = ? AND sequence = ? AND apply_type = 0;
```

### 查询某个序号的或签节点
```sql
SELECT * FROM b_wave_process_node 
WHERE process_id = ? AND sequence = ? AND apply_type = 1;
```

## 注意事项

1. **与签和或签节点**：会为每个用户生成一个独立的节点记录，但使用相同的 `sequence`
2. **依次审批和抄送节点**：只生成一个节点记录
3. **用户ID验证**：如果用户ID格式错误，会记录警告日志但不中断流程
4. **空用户列表**：如果没有用户列表，会生成一个 `user_id` 为 `null` 的记录
5. **索引优化**：建议为 `apply_type` 和 `sequence` 组合创建索引以提高查询性能

## 文件更新列表

1. `ApplyTypeEnum.java` - 新增审批类型枚举
2. `BWaveProcessNode.java` - 添加 `applyType` 字段
3. `DingTalkProcessConverter.java` - 重写转换逻辑
4. `BWAVE_PROCESS_TABLE_UPDATE_SQL.sql` - 数据库表结构更新SQL

所有更新都已完成，系统现在支持完整的审批类型功能。
