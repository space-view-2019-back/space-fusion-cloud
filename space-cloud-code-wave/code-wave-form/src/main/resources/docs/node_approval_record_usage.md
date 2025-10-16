# 流程节点审批记录功能使用说明

## 概述

本功能通过专门的数据库表 `b_process_node_approval_record` 来记录每个BPMN节点的审批状态（同意/拒绝），解决了通过流程变量判断节点状态不准确的问题。

## 数据库表结构

### PostgreSQL 建表语句

```sql
-- 流程节点审批记录表
CREATE TABLE b_process_node_approval_record (
    id BIGSERIAL PRIMARY KEY,
    process_instance_id VARCHAR(64) NOT NULL,
    bpmn_node_id VARCHAR(128) NOT NULL,
    ding_talk_node_id VARCHAR(64),
    node_name VARCHAR(255) NOT NULL,
    node_type VARCHAR(50) NOT NULL,
    approval_status VARCHAR(20) NOT NULL,
    approver_id VARCHAR(64),
    approver_name VARCHAR(100),
    approval_time TIMESTAMP,
    approval_comment TEXT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_by VARCHAR(64),
    update_by VARCHAR(64),
    deleted INTEGER NOT NULL DEFAULT 0
);

-- 创建唯一索引
CREATE UNIQUE INDEX uk_process_node ON b_process_node_approval_record (process_instance_id, bpmn_node_id, deleted) WHERE deleted = 0;

-- 创建其他索引
CREATE INDEX idx_process_instance ON b_process_node_approval_record (process_instance_id);
CREATE INDEX idx_bpmn_node ON b_process_node_approval_record (bpmn_node_id);
CREATE INDEX idx_approval_status ON b_process_node_approval_record (approval_status);
CREATE INDEX idx_approval_time ON b_process_node_approval_record (approval_time);
```

## 功能特性

### 1. 自动记录节点审批状态

当用户进行审批操作时，系统会自动记录当前节点的审批状态：

- **同意**：`APPROVED`
- **拒绝**：`REJECTED`
- **跳过**：`SKIPPED`（撤销、回退等操作）
- **待审批**：`PENDING`

### 2. 节点执行状态展示

在审批详情接口中，会返回 `nodeExecutionList` 字段，包含每个节点的执行状态：

```json
{
  "nodeExecutionList": [
    {
      "dingTalkNodeId": "66362",
      "dingTalkNodeName": "审批66362",
      "dingTalkNodeType": "APPROVER",
      "bpmnNodeId": "UserTask_66362",
      "executionStatus": "COMPLETED",
      "approvalStatus": "REJECTED",
      "isCurrentNode": false,
      "handler": "张三",
      "handleTime": "2025-01-16T16:12:15",
      "comment": "审批拒绝"
    }
  ]
}
```

### 3. 节点状态映射

- **钉钉节点ID** ↔ **BPMN节点ID** 映射
- **业务审批状态** ↔ **节点审批状态** 转换
- **执行状态** 判断（未开始/处理中/已完成/已跳过）

## 使用方法

### 1. 数据库初始化

执行 `b_process_node_approval_record.sql` 脚本创建表结构。

### 2. 审批操作

用户进行审批操作时，系统会自动记录节点状态，无需额外操作。

### 3. 查询节点状态

通过审批详情接口获取节点执行状态列表：

```java
// 在 BProcessApprovalRecordServiceImpl.getApprovalDetail 方法中
List<ProcessApprovalVO.ProcessNodeExecutionVO> nodeExecutionList = buildNodeExecutionStatus(record);
vo.setNodeExecutionList(nodeExecutionList);
```

## 核心类说明

### 1. BProcessNodeApprovalRecord

节点审批记录实体类，对应数据库表。

### 2. NodeApprovalStatusEnum

节点审批状态枚举：
- `PENDING`: 待审批
- `APPROVED`: 已同意
- `REJECTED`: 已拒绝
- `SKIPPED`: 已跳过

### 3. ProcessApprovalVO.ProcessNodeExecutionVO

节点执行状态VO，用于前端展示。

### 4. BProcessNodeApprovalRecordService

节点审批记录服务，提供记录和查询功能。

## 优势

1. **数据准确性**：直接记录审批结果，不依赖复杂的流程变量解析
2. **查询效率**：通过索引快速查询，性能好
3. **维护简单**：逻辑清晰，易于理解和维护
4. **扩展性强**：可以记录更多审批相关信息
5. **历史追溯**：完整记录每个节点的审批历史

## 注意事项

1. 确保在审批操作成功后调用记录方法
2. BPMN节点ID生成规则：`节点类型前缀 + 钉钉节点ID`
3. 节点ID映射需要与流程定义保持一致
4. 建议定期清理历史数据以保持性能

## 示例场景

### 场景：审批66362节点被拒绝

1. 用户点击"拒绝"按钮
2. 系统调用 `processApproval` 方法
3. 审批成功后，调用 `recordNodeApprovalStatus` 方法
4. 记录节点状态：`REJECTED`
5. 前端通过 `nodeExecutionList` 显示节点状态为"已拒绝"

这样就解决了"审批66362"节点状态识别的问题。
