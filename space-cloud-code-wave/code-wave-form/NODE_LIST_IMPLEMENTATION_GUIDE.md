# 节点列表实现指南

## 概述

本文档介绍了钉钉流程节点列表功能的实现，该功能允许将节点以列表形式传递和处理，简化了节点结构的处理逻辑。

## 功能特性

1. **节点列表传递**：将节点以列表形式传递，所有节点在同一层级
2. **条件分支校验**：对于条件节点，只校验条件分支中的第一个节点和它后面跟着的节点
3. **条件节点匹配**：支持conditionNodes中的节点匹配和校验
4. **参数提取**：从节点列表直接提取参数到variables Map
5. **简化结构**：避免了复杂的嵌套结构处理

## 核心组件

### 1. ProcessApprovalSubmitDTO 更新

修改了节点配置字段：

```java
public class ProcessApprovalSubmitDTO {
    // 钉钉流程节点配置列表（可选）
    // 用于指定审批流程的节点配置，所有节点都在同一层级
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;
}
```

### 2. DingTalkProcessNodeValidator 更新

添加了节点列表校验方法：

```java
/**
 * 校验节点列表配置
 */
public void validateProcessNodeConfigList(List<DingTalkProcessNodeSubmitDTO> nodeList, ProcessConfigInfo processConfig)

/**
 * 从节点列表提取参数到variables Map
 */
public Map<String, Object> extractVariablesFromNodeList(List<DingTalkProcessNodeSubmitDTO> nodeList, Map<String, Object> formData)
```

**重要变更**：移除了对 `childNode` 字段的引用，因为所有节点都在列表中，不再需要嵌套结构。

### 3. DingTalkProcessNodeSubmitDTO 更新

移除了 `childNode` 字段：

```java
public class DingTalkProcessNodeSubmitDTO {
    // 基础信息
    private DingTalkNodeTypeEnum type;
    private String name;
    private String nodeId;
    private String prevId;

    // 节点属性（显式结构化）
    private DingTalkProcessNodeSubmitPropertiesDTO properties;

    // 注意：不再有 childNode 字段，所有节点都在 processNodeConfigList 中
}
```

### 4. DynamicDataInsertDTO 更新

修改了节点配置字段：

```java
public class DynamicDataInsertDTO {
    // 钉钉流程节点配置列表（启动审批流程时使用）
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;
}
```

## 使用方式

### 1. 前端调用

```javascript
const submitData = {
    busType: 'LOW_CODE_BUSINESS',
    refId: formId,
    mainTableData: formData,
    processNodeConfigList: [
        {
            nodeId: 'start',
            type: 'START',
            name: '开始',
            properties: { ... }
        },
        {
            nodeId: 'approver1',
            type: 'APPROVER',
            name: '审批人1',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: [1, 2, 3]
            }
        },
        {
            nodeId: 'condition1',
            type: 'CONDITION',
            name: '条件1',
            properties: { ... }
        }
    ],
    currentUserId: currentUser.id,
    refInfo: refInfoJson
};

const response = await fetch('/process/approval/submit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(submitData)
});
```

### 2. 后端处理

```java
@Override
public Long submitApproval(ProcessApprovalSubmitDTO submitDTO) {
    // 校验
    submitDTO.valid();
    
    // 获取流程配置
    ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
        submitDTO.getRefId(), submitDTO.getBusType().getType());
    
    // 构建流程变量
    Map<String, Object> processVariables = buildProcessVariables(submitDTO, processConfig);
    
    // 启动流程
    String processInstanceId = flowableProcessService.startProcess(
        record.getId(), 
        submitDTO.getRefId(),
        submitDTO.getBusType().getType(),
        processVariables
    );
}
```

### 3. 节点列表校验

```java
private Map<String, Object> buildProcessVariables(ProcessApprovalSubmitDTO submitDTO, ProcessConfigInfo processConfig) {
    Map<String, Object> variables = new HashMap<>();
    
    if (ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(submitDTO.getBusType())) {
        // 合并主表和子表数据
        Map<String, Object> formData = buildFormData(submitDTO);
        
        // 使用节点列表配置
        if (CollectionUtil.isNotEmpty(submitDTO.getProcessNodeConfigList())) {
            // 校验节点列表配置
            processNodeValidator.validateProcessNodeConfigList(submitDTO.getProcessNodeConfigList(), processConfig);
            
            // 从节点列表提取流程变量
            Map<String, Object> dingTalkVariables = processNodeValidator.extractVariablesFromNodeList(
                submitDTO.getProcessNodeConfigList(), formData);
            
            variables.putAll(dingTalkVariables);
        }
    }
    
    return variables;
}
```

## 条件节点处理

### 1. 条件分支校验逻辑

根据流程图，系统现在支持条件分支的精确校验：

- **条件分支1（优先级1）**：只校验"时长判断"和"部门领导审批"节点
- **条件分支2（优先级2）**：只校验"时长判断"和"审批46702"节点  
- **条件分支3（优先级3）**：只校验"默认条件"节点

### 2. 条件节点标识

条件节点在列表中通过类型标识：

```java
{
    nodeId: 'condition1',
    type: 'CONDITION',
    name: '条件1',
    properties: {
        // 条件配置
    }
}
```

### 3. 条件匹配逻辑

系统会按照以下逻辑处理条件节点：

1. 根据提交的节点列表，确定需要校验的条件分支
2. 只校验条件分支中的第一个节点和它后面跟着的节点
3. 匹配原始配置中对应的节点
4. 校验节点类型和属性匹配

### 4. 参数提取

节点的参数会被提取到variables Map中：

```java
Map<String, Object> variables = new HashMap<>();
variables.put("approvalType_approver1", "SPECIFIED_MEMBER");
variables.put("actType_approver1", "AND");
variables.put("approvers_approver1", [1, 2, 3]);
```

## 迁移指南

### 从传统节点结构迁移到节点列表

1. **前端改造**：
   - 将嵌套的节点结构转换为扁平化列表
   - 在提交审批时使用`processNodeConfigList`字段

2. **后端兼容**：
   - 系统现在只支持节点列表方式
   - 移除了对传统嵌套结构的支持

3. **数据验证**：
   - 节点列表会进行完整性验证
   - 条件节点匹配会进行严格校验

## 注意事项

1. **条件分支校验**：对于条件节点，只校验条件分支中的第一个节点和它后面跟着的节点
2. **条件节点处理**：conditionNodes中的节点会被完全忽略，不参与校验
3. **节点顺序**：列表中的节点顺序很重要，特别是条件节点
4. **参数提取**：每个节点的参数会以`{参数名}_{节点ID}`的格式存储
5. **性能优化**：列表结构减少了嵌套遍历，提高了处理效率

## 测试用例

参考以下测试类中的测试用例：

### 1. DingTalkProcessNodeValidatorNodeListTest
- 基本节点列表校验
- 条件节点匹配校验
- 参数提取功能测试
- 错误场景处理测试

### 2. DingTalkProcessNodeValidatorConditionBranchTest
- 条件分支1校验（优先级1 - 左侧红色框）
- 条件分支2校验（优先级2 - 中间路径）
- 条件分支3校验（优先级3 - 右侧路径）
- 混合条件分支校验
- 条件分支节点类型不匹配测试
- 条件分支节点缺失测试

## 总结

节点列表功能提供了更简洁和高效的节点处理方式，特别适合复杂的条件分支场景。通过列表结构，可以：

1. 简化前端数据处理
2. 提高后端校验效率
3. 支持更复杂的条件匹配逻辑
4. 减少代码复杂度

建议新项目直接使用节点列表方式，现有项目需要逐步迁移。
