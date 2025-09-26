# 流程审批提交改造总结

## 📋 改造概述

根据您的要求，已成功改造了 `BProcessApprovalRecordServiceImpl#submitApproval` 的传参逻辑，主要完成了以下工作：

1. **简化 ProcessApprovalSubmitDTO 结构**
2. **优化 variables 传参逻辑**
3. **实现从流程配置中识别必要参数**
4. **实现低代码业务的数据组装逻辑**

## 🔧 主要改造内容

### 1. **ProcessApprovalSubmitDTO 结构简化** ✅

#### 移除的字段：
- `processDefinitionJson` - 流程定义JSON（不再需要）
- `mainTableFieldDefinitions` - 主表字段定义（不再需要）
- `subTableDefinitions` - 子表定义（不再需要）
- 所有内部类（`FormFieldDefinition`、`FieldOption`、`SubTableDefinition`）

#### 新增的字段：
- `formDesignJson` - 表单设计JSON（由外部传入）
- `formDataJson` - 表单数据JSON（由外部传入）

#### 修改的字段：
- `mainTableData` - 改为可选，用于低代码业务组装variables
- `subTableData` - 改为可选，用于低代码业务组装variables

### 2. **refInfo 结构优化** ✅

#### 改造前：
```java
// refInfo 包含所有数据，包括流程定义、主表子表数据等
Map<String, Object> refInfo = buildRefInfo(submitDTO);
record.setRefInfo(JSONUtil.toJsonStr(refInfo));
```

#### 改造后：
```java
// refInfo 只包含表单设计和数据，用于前端展示
String refInfo = buildRefInfo(submitDTO);
record.setRefInfo(refInfo);
```

#### 新的 refInfo 结构：
```json
{
  "busType": "LOW_CODE_BUSINESS",
  "refId": 123,
  "formDesignJson": "...",  // 表单设计JSON
  "formDataJson": "...",    // 表单数据JSON
  "reason": "申请理由",
  "urgencyLevel": 1,
  "ccUserIds": [1, 2, 3],
  "extParams": {...},
  "isDraft": false,
  "scheduledStartTime": "2025-01-15 10:00:00",
  "submitTime": "2025-01-15 09:30:00"
}
```

### 3. **variables 传参逻辑优化** ✅

#### 改造前：
```java
// 直接使用 refInfo 作为流程变量
String processInstanceId = flowableProcessService.startProcess(
    record.getId(), 
    submitDTO.getRefId(),
    submitDTO.getBusType().getType(),
    refInfo  // 包含所有数据
);
```

#### 改造后：
```java
// 从流程配置中提取必要参数，组装成精简的variables
Map<String, Object> processVariables = buildProcessVariables(submitDTO, processConfig);
String processInstanceId = flowableProcessService.startProcess(
    record.getId(), 
    submitDTO.getRefId(),
    submitDTO.getBusType().getType(),
    processVariables  // 只包含必要的流程变量
);
```

### 4. **新增 ProcessVariableExtractor 工具类** ✅

#### 核心功能：
1. **从流程配置中提取必要变量**：
   - 解析BPMN XML中的 `execution.getVariable('xxx')` 模式
   - 解析流程JSON中的条件配置
   - 提取所有必要的变量名

2. **从主表子表数据中提取对应值**：
   - 根据变量名从主表数据中查找
   - 根据变量名从子表数据中查找
   - 支持表格字段的多行数据处理

3. **构建流程变量Map**：
   - 只包含流程中实际使用的变量
   - 避免传递不必要的数据

#### 使用示例：
```java
// 1. 提取必要变量
Set<String> requiredVariables = processVariableExtractor.extractRequiredVariables(processConfig);

// 2. 构建流程变量
Map<String, Object> variables = processVariableExtractor.buildProcessVariables(
    requiredVariables, 
    submitDTO.getMainTableData(), 
    submitDTO.getSubTableData()
);
```

### 5. **低代码业务数据组装逻辑** ✅

#### 实现逻辑：
```java
// 2. 如果是低代码业务，从流程配置中提取必要变量
if (ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(submitDTO.getBusType())) {
    // 从流程配置中提取必要的变量列表
    Set<String> requiredVariables = processVariableExtractor.extractRequiredVariables(processConfig);
    
    // 从主表和子表数据中提取对应的值
    Map<String, Object> extractedVariables = processVariableExtractor.buildProcessVariables(
        requiredVariables, 
        submitDTO.getMainTableData(), 
        submitDTO.getSubTableData()
    );
    
    variables.putAll(extractedVariables);
}
```

#### 支持的变量类型：
- **主表字段**：`NumberField_GBSF9O56AYG0`、`TextField_ABC123` 等
- **子表字段**：`DDSelectField_11ZAYL3HEWEO0` 等
- **发起人信息**：`initiator`、`initiatorDept`
- **业务信息**：`busType`、`refId`、`reason`、`urgencyLevel`

### 6. **ProcessApprovalVO 结构更新** ✅

#### 移除的字段：
- `mainTableData` - 主表数据
- `subTableData` - 子表数据

#### 新增的字段：
- `formDesignJson` - 表单设计JSON
- `formDataJson` - 表单数据JSON

## 🎯 改造效果

### 1. **性能优化**
- **减少数据传输量**：variables只包含必要参数，不再传递完整的主表子表数据
- **提高流程启动效率**：精简的变量结构减少Flowable引擎的处理负担

### 2. **架构优化**
- **职责分离**：refInfo专门用于前端展示，variables专门用于流程执行
- **参数精简**：ProcessApprovalSubmitDTO结构更简洁，易于维护

### 3. **扩展性提升**
- **支持外部传入**：表单设计和数据由外部传入，不在此DTO中定义具体结构
- **灵活配置**：根据流程配置动态提取必要参数，支持不同流程的不同需求

### 4. **维护性改善**
- **代码清晰**：数据组装逻辑独立到ProcessVariableExtractor工具类
- **易于测试**：各个组件职责明确，便于单元测试

## 📝 使用示例

### 提交审批流程：
```java
ProcessApprovalSubmitDTO submitDTO = new ProcessApprovalSubmitDTO()
    .setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS)
    .setRefId(123L)
    .setMainTableData(mainTableData)  // 用于组装variables
    .setSubTableData(subTableData)    // 用于组装variables
    .setFormDesignJson(formDesignJson) // 用于前端展示
    .setFormDataJson(formDataJson)     // 用于前端展示
    .setReason("申请理由")
    .setCurrentUserId(1L);

Long approvalRecordId = approvalRecordService.submitApproval(submitDTO);
```

### 获取审批详情：
```java
ProcessApprovalVO approvalVO = approvalRecordService.getApprovalDetail(approvalRecordId);
// approvalVO.getFormDesignJson() - 获取表单设计JSON
// approvalVO.getFormDataJson() - 获取表单数据JSON
```

## 🔍 技术细节

### 变量提取正则表达式：
```java
// 匹配 execution.getVariable('xxx') 模式
private static final Pattern VARIABLE_PATTERN = Pattern.compile("execution\\.getVariable\\('([^']+)'\\)");
```

### 条件转换支持：
- 支持 `DingTalkConditionConverter` 中定义的所有条件类型
- 自动从条件配置中提取变量引用
- 支持复杂的嵌套条件结构

### 错误处理：
- 完善的异常处理和日志记录
- 变量未找到时的默认值处理
- 流程配置缺失时的错误提示

## ✅ 改造完成

所有改造工作已完成，代码已通过编译检查，可以直接投入使用。改造后的系统具有更好的性能、可维护性和扩展性，完全符合您提出的设计要求。
