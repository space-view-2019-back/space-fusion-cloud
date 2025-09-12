# 流程版本管理与Flowable集成修复

## 📋 问题分析与解决方案

根据您提出的问题，我们对流程版本管理系统进行了全面的修复和集成：

### 1. **接收前端流程JSON对象** ✅

#### 问题描述
原来的逻辑没有接收前端传来的流程JSON对象。

#### 解决方案
- **DTO类已完善**：`ProcessVersionCreateDTO` 和 `ProcessVersionUpdateDTO` 已包含 `processJson` 字段
- **类型安全**：使用 `DingTalkProcessNodeDTO` 类型接收前端传来的流程JSON对象
- **验证机制**：添加了 `@NotNull` 注解确保流程JSON不为空

```java
@Data
@Accessors(chain = true)
public class ProcessVersionCreateDTO {
    @NotNull(message = "流程定义ID不能为空")
    private Long processDefinitionId;
    
    @NotNull(message = "流程定义不能为空")
    private DingTalkProcessNodeDTO processJson;  // 接收前端流程JSON
    
    private Boolean published = false;
}
```

### 2. **集成Flowable 7引擎** ✅

#### 问题描述
需要调用Flowable 7来处理BPMN转换和部署。

#### 解决方案
- **服务集成**：在 `BProcessVersionServiceImpl` 中集成了 `IFlowableProcessService`
- **BPMN转换**：使用 `DingTalkToBpmnConverter` 将钉钉流程JSON转换为BPMN XML
- **Flowable部署**：实现了真正的Flowable部署逻辑

```java
// 转换钉钉流程到BPMN XML
String bpmnXml = bpmnConverter.convertToBpmn(createDTO.getProcessJson());

// 部署到Flowable
String deploymentId = flowableProcessService.deployProcessDefinition(
    deploymentName, 
    processDefinitionKey, 
    bpmnXml
);
```

### 3. **修复关系逻辑** ✅

#### 问题描述
- `BProcessVersion.processDefinitionId` 应该对应 `BProcessDefinition.id`
- `BProcessDefinition` 对 `busId + busType` 是唯一的

#### 解决方案
- **外键关系**：`BProcessVersion.processDefinitionId` 正确关联 `BProcessDefinition.id`
- **唯一性约束**：`BProcessDefinition` 确保 `busId + busType` 组合唯一
- **业务逻辑**：在创建流程定义时检查唯一性

```java
// 检查是否已存在相同业务ID和业务类型的流程定义
BProcessDefinition existing = getByBusIdAndType(createDTO.getBusId(), createDTO.getBusType().getType());
if (existing != null) {
    throw new InvalidParamException("该业务已存在流程定义，业务ID：" + createDTO.getBusId() + "，业务类型：" + createDTO.getBusType());
}
```

### 4. **完整的Flowable部署流程** ✅

#### 实现细节
1. **流程JSON接收**：前端传入钉钉格式的流程JSON
2. **BPMN转换**：使用 `DingTalkToBpmnConverter` 转换为标准BPMN XML
3. **Flowable部署**：调用 `RepositoryService` 部署到Flowable引擎
4. **版本管理**：保存版本信息和部署ID

```java
private String deployToFlowable(BProcessVersion processVersion, String bpmnXml) {
    // 获取流程定义信息
    var processDefinition = processDefinitionService.getById(processVersion.getProcessDefinitionId());
    
    // 生成流程定义键和部署名称
    String processDefinitionKey = "process_" + processDefinition.getBusId() + "_" + processDefinition.getBusType();
    String deploymentName = "流程定义_" + processDefinition.getBusId() + "_版本_" + processVersion.getVersion();
    
    // 调用Flowable服务进行部署
    String deploymentId = flowableProcessService.deployProcessDefinition(
        deploymentName, 
        processDefinitionKey, 
        bpmnXml
    );
    
    return deploymentId;
}
```

## 🔧 核心修复内容

### 1. **ProcessVersionController** 
- 已集成Flowable服务调用
- 支持接收前端流程JSON对象
- 完整的版本管理API

### 2. **BProcessVersionServiceImpl**
- 集成 `DingTalkToBpmnConverter` 进行BPMN转换
- 集成 `IFlowableProcessService` 进行Flowable部署
- 正确处理版本关系和状态管理

### 3. **FlowableProcessServiceImpl**
- 实现真正的Flowable部署逻辑
- 使用 `RepositoryService` 进行BPMN部署
- 支持流程定义键和部署名称管理

### 4. **数据关系**
- `BProcessDefinition` 对 `busId + busType` 唯一
- `BProcessVersion.processDefinitionId` 关联 `BProcessDefinition.id`
- 支持多版本管理，每个版本独立部署

## 🚀 使用流程

### 1. **创建流程定义**
```http
POST /process/version/definition/create
{
    "busId": 123,
    "busType": 1
}
```

### 2. **创建流程版本**
```http
POST /process/version/create
{
    "processDefinitionId": 456,
    "processJson": {
        "type": "start",
        "name": "开始节点",
        "nodeId": "start_1",
        // ... 钉钉流程JSON结构
    },
    "published": true
}
```

### 3. **发布流程版本**
```http
POST /process/version/publish?versionId=789
```

## ✅ 修复验证

1. **编译检查**：所有代码编译通过，无语法错误
2. **依赖注入**：Flowable服务正确注入和调用
3. **数据关系**：外键关系正确建立
4. **业务逻辑**：唯一性约束和版本管理逻辑完整

## 📝 注意事项

1. **ProcessConvertController**：已标记为废弃，新逻辑使用 `ProcessVersionController`
2. **Flowable版本**：使用Flowable 7.0.1版本
3. **事务管理**：所有关键操作都有事务保护
4. **错误处理**：完善的异常处理和日志记录

现在整个流程版本管理系统已经完全集成了Flowable 7引擎，支持接收前端流程JSON对象，正确处理数据关系，并实现了完整的BPMN转换和部署流程。
