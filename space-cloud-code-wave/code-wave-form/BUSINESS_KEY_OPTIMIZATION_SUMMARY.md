# 使用 businessKey 优化审批记录查询

## 📋 修改概述

根据用户反馈"同一个表单可以开启多次审批"的需求，优化了审批记录查询逻辑，优先使用 `businessKey`（审批记录ID）作为主要关联字段，解决时序依赖问题并提高查询可靠性。

## 🔧 核心修改内容

### 1. **ProcessExecutionListener 优化** ✅

#### 流程开始事件 (`handleProcessStart`)
- **优先使用 businessKey 查询**：通过 `Long.valueOf(businessKey)` 直接查询审批记录
- **兜底方案**：如果 businessKey 查询失败，再通过 `processInstanceId` 查询
- **自动更新 processInstanceId**：确保审批记录的 `processInstanceId` 字段已更新

```java
// 1. 优先通过businessKey（审批记录ID）获取审批记录
BProcessApprovalRecord approvalRecord = null;
if (businessKey != null && !businessKey.trim().isEmpty()) {
    try {
        Long approvalRecordId = Long.valueOf(businessKey);
        approvalRecord = approvalRecordService.getById(approvalRecordId);
        log.info("通过businessKey查询到审批记录，ID：{}", approvalRecordId);
    } catch (NumberFormatException e) {
        log.warn("businessKey格式不正确，无法转换为Long类型：{}", businessKey);
    }
}

// 2. 如果businessKey查询失败，再通过processInstanceId查询（兜底方案）
if (approvalRecord == null) {
    approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
    log.info("通过processInstanceId查询到审批记录，processInstanceId：{}", processInstanceId);
}
```

#### 流程结束事件 (`handleProcessEnd`)
- 采用相同的查询策略
- 确保流程结束时的数据一致性

### 2. **ProcessTaskListener 优化** ✅

#### 任务创建事件 (`handleTaskCreated`)
- 由于任务监听器只能获取 `processInstanceId`，保持原有查询方式
- 添加日志记录审批记录ID，便于调试

#### 任务完成事件 (`handleTaskCompleted`)
- 同样保持通过 `processInstanceId` 查询
- 添加日志记录审批记录ID

### 3. **保持 Hutool 雪花算法** ✅

审批记录ID继续使用 Hutool 的雪花算法生成：
```java
record.setId(IdUtil.getSnowflakeNextId());
```

## 🎯 解决的问题

### 1. **时序依赖问题**
- **问题**：原来使用 `processInstanceId` 查询，存在更新延迟风险
- **解决**：优先使用 `businessKey`，在流程启动时就确定，无时序问题

### 2. **多审批场景支持**
- **问题**：同一个表单可以多次审批，`refId` 会重复
- **解决**：使用审批记录ID作为 `businessKey`，每次审批都有唯一标识

### 3. **数据一致性**
- **问题**：流程启动成功但更新 `processInstanceId` 失败可能导致不一致
- **解决**：`businessKey` 查询为主，`processInstanceId` 更新为辅

## 🔄 查询策略

### 优先级顺序
1. **businessKey 查询**（主要方式）
   - 直接通过审批记录ID查询
   - 无时序问题，查询速度快
   - 支持多审批场景

2. **processInstanceId 查询**（兜底方案）
   - 当 businessKey 查询失败时使用
   - 确保系统健壮性

### 自动更新机制
- 查询到审批记录后，自动检查并更新 `processInstanceId` 字段
- 确保其他查询场景的数据完整性

## 📊 优势总结

1. ✅ **解决时序问题**：`businessKey` 在流程启动时就确定
2. ✅ **支持多审批**：每个审批记录都有唯一ID
3. ✅ **提高可靠性**：减少因数据更新失败导致的不一致
4. ✅ **简化逻辑**：不需要复杂的回填和更新操作
5. ✅ **保持兼容性**：仍然保留 `processInstanceId` 字段用于其他查询场景
6. ✅ **使用雪花算法**：确保ID的全局唯一性和性能

## 🚀 使用场景

### 适用场景
- 同一个表单多次审批
- 需要快速查询审批记录
- 对数据一致性要求高的场景

### 查询示例
```java
// 通过 businessKey 查询（推荐）
Long approvalRecordId = Long.valueOf(businessKey);
BProcessApprovalRecord record = approvalRecordService.getById(approvalRecordId);

// 通过 processInstanceId 查询（兜底）
BProcessApprovalRecord record = approvalRecordService.getByProcessInstanceId(processInstanceId);
```

## 📝 注意事项

1. **businessKey 格式**：必须是可转换为 Long 类型的字符串
2. **异常处理**：包含 NumberFormatException 处理，确保系统稳定性
3. **日志记录**：添加详细的日志，便于问题排查
4. **向后兼容**：保持原有 API 不变，只是内部查询策略优化

---

**修改时间**：2025-01-27  
**修改人员**：AI Assistant  
**影响范围**：ProcessExecutionListener, ProcessTaskListener  
**测试建议**：验证多审批场景下的查询正确性
