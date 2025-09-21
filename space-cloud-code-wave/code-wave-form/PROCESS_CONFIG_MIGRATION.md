# 流程配置获取方式迁移

## 📋 修改概述

根据您的要求，已将 `ProcessApprovalController` 和 `InternalProcessController` 中所有操作获取流程配置的方式从原来的单一 `busId` 查询改为 `busId + busType` 的联合查询方式。

## 🔧 核心修改内容

### 1. **新增流程配置信息类** ✅

创建了 `ProcessConfigInfo` 类，用于封装流程配置信息：

```java
@Data
@Accessors(chain = true)
public class ProcessConfigInfo {
    private BProcessDefinition processDefinition;      // 流程定义信息
    private ProcessVersionVO latestPublishedVersion;   // 最新已发布版本
    private Boolean hasPublishedVersion;               // 是否有已发布版本
    private String processDefinitionKey;               // 流程定义键
    private String bpmnXml;                           // BPMN XML内容
    private String processJson;                       // 流程JSON内容
}
```

### 2. **扩展流程定义服务** ✅

在 `IBProcessDefinitionService` 中新增方法：

```java
/**
 * 根据业务ID和业务类型获取流程配置（包含流程定义和最新已发布版本）
 */
ProcessConfigInfo getProcessConfigByBusIdAndType(Long busId, Integer busType);
```

实现逻辑：
1. 根据 `busId + busType` 查询 `BProcessDefinition`
2. 获取该流程定义的最新已发布版本 `BProcessVersion`
3. 构建完整的流程配置信息

### 3. **升级Flowable流程服务** ✅

#### 接口更新
- 保留旧版本 `startProcess(Long businessKey, Long busId, Map<String, Object> variables)` 并标记为 `@Deprecated`
- 新增版本 `startProcess(Long businessKey, Long busId, Integer busType, Map<String, Object> variables)`

#### 实现更新
- 使用新的 `ProcessConfigInfo` 获取流程配置
- 支持 `busId + busType` 的联合查询
- 确保只有已发布的流程版本才能启动流程实例

### 4. **更新审批记录服务** ✅

修改 `BProcessApprovalRecordServiceImpl.submitApproval()` 方法：

```java
// 旧版本（已废弃）
String processInstanceId = flowableProcessService.startProcess(
    record.getId(), 
    submitDTO.getRefId(),  // 使用refId作为busId查询流程配置
    refInfo
);

// 新版本
String processInstanceId = flowableProcessService.startProcess(
    record.getId(), 
    submitDTO.getRefId(),  // 使用refId作为busId查询流程配置
    submitDTO.getBusType(), // 添加busType参数
    refInfo
);
```

## 🔄 数据流程

### 新的流程配置获取流程

```mermaid
graph TD
    A[ProcessApprovalController] --> B[IBProcessApprovalRecordService]
    B --> C[IFlowableProcessService.startProcess]
    C --> D[IBProcessDefinitionService.getProcessConfigByBusIdAndType]
    D --> E[根据busId+busType查询BProcessDefinition]
    E --> F[获取最新已发布版本BProcessVersion]
    F --> G[构建ProcessConfigInfo]
    G --> H[启动Flowable流程实例]
```

### 关键查询逻辑

1. **流程定义查询**：
   ```sql
   SELECT * FROM b_process_definition 
   WHERE bus_id = ? AND bus_type = ? AND is_active = true
   ```

2. **最新已发布版本查询**：
   ```sql
   SELECT * FROM b_process_version 
   WHERE process_definition_id = ? AND published = true 
   ORDER BY version DESC LIMIT 1
   ```

## ✅ 修改验证

### 1. **编译检查**
- 所有代码编译通过，无语法错误
- 仅存在2个警告（未使用的字段和类型安全警告）

### 2. **接口兼容性**
- 保持了向后兼容性
- 旧接口标记为废弃但仍可使用
- 新接口提供更精确的流程配置查询

### 3. **数据一致性**
- 确保 `busId + busType` 组合的唯一性
- 只有已发布的流程版本才能启动流程实例
- 流程定义键格式：`process_{busId}_{busType}`

## 📝 使用说明

### 对于前端调用
前端调用方式保持不变，因为修改主要在服务层：

```javascript
// 提交审批流程
POST /process/approval/submit
{
    "busType": 1,
    "refId": 123,
    "formData": {...},
    "subFormData": {...}
}
```

### 对于内部服务调用
内部服务调用方式也保持不变：

```javascript
// 内部提交审批
POST /internal/process/submit
{
    "busType": 1,
    "refId": 123,
    "formData": {...}
}
```

## 🚀 优势

1. **更精确的流程配置查询**：通过 `busId + busType` 组合确保查询到正确的流程配置
2. **版本管理**：只使用已发布的流程版本启动流程实例
3. **向后兼容**：保持现有API接口不变
4. **数据一致性**：确保流程定义和版本的关联关系正确

## ⚠️ 注意事项

1. **旧接口废弃**：`startProcess(Long businessKey, Long busId, Map<String, Object> variables)` 已标记为废弃
2. **流程版本要求**：只有已发布的流程版本才能启动流程实例
3. **数据完整性**：确保 `BProcessDefinition` 和 `BProcessVersion` 的数据完整性

现在整个流程配置获取系统已经完全迁移到使用 `busId + busType` 的联合查询方式，确保了流程配置的准确性和一致性！
