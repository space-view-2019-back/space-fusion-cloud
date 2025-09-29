# 钉钉流程节点配置校验指南

## 📋 概述

本文档详细说明了钉钉流程节点配置校验器的功能、使用方法和校验规则。该校验器用于确保前端传入的钉钉流程节点配置与低代码定义的流程配置保持一致。

## 🏗️ 架构设计

### 核心组件

1. **DingTalkProcessNodeValidator** - 钉钉流程节点配置校验器
2. **BProcessApprovalRecordServiceImpl** - 审批记录服务（集成校验器）
3. **ProcessConfigInfo** - 流程配置信息（包含processJson）

### 校验流程

```
前端钉钉配置 → 校验器 → 与低代码配置比对 → 校验通过/失败 → 继续/抛出异常
```

## 🔧 校验功能

### 1. 基础校验

- **空值校验**：确保钉钉配置和流程配置不为空
- **JSON格式校验**：确保processJson可以正确解析
- **节点结构校验**：确保节点ID、类型、名称匹配

### 2. 流程结构校验

#### 节点ID匹配
- 校验提交的配置中所有节点ID与定义的配置完全一致
- 不允许缺少节点或多余节点

#### 节点类型匹配
- 校验每个节点的类型（APPROVER、ROUTE、CONDITION等）是否匹配
- 确保节点类型符合预期

#### 节点名称匹配
- 如果定义的节点有名称，则提交的节点名称必须完全匹配
- 支持空名称的情况

### 3. 节点配置校验

#### 必需属性校验
根据节点类型校验必需属性：

- **APPROVER节点**：`approvalType`、`actType`
- **ROUTE节点**：`conditions`
- **NOTIFIER节点**：`notifyType`
- **CONDITION节点**：`conditions`

#### 属性值范围校验
- **审批类型**：`user`、`role`、`department`、`common`
- **逻辑操作符**：`eq`、`ne`、`gt`、`ge`、`lt`、`le`、`in`、`notIn`、`like`、`notLike`

### 4. 审批人范围校验

#### 审批人类型匹配
- 校验审批人类型是否与定义的一致
- 支持用户、角色、部门、通用审批人类型

#### 审批人范围限制
- 如果定义了审批人范围，校验提交的审批人是否在允许范围内
- 防止越权审批

### 5. 条件表达式校验

#### 条件字段校验
- 校验条件中使用的字段是否在允许范围内
- 防止使用未定义的字段

#### 条件值范围校验
- 支持数值范围校验
- 支持枚举值校验
- 可扩展更多业务规则

## 📝 使用方法

### 1. 在审批服务中集成

```java
@Autowired
private DingTalkProcessNodeValidator processNodeValidator;

// 在buildProcessVariables方法中调用
if (ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(submitDTO.getBusType())) {
    // 校验钉钉流程节点配置与低代码定义的流程配置是否一致
    processNodeValidator.validateProcessNodeConfig(
        submitDTO.getProcessNodeConfig(), 
        processConfig
    );
    log.info("钉钉流程节点配置校验通过");
    
    // 继续处理...
}
```

### 2. 直接调用校验器

```java
@Autowired
private DingTalkProcessNodeValidator validator;

public void validateProcess(DingTalkProcessNodeDTO processNodeConfig, ProcessConfigInfo processConfig) {
    try {
        validator.validateProcessNodeConfig(processNodeConfig, processConfig);
        log.info("流程配置校验通过");
    } catch (InvalidParamException e) {
        log.error("流程配置校验失败: {}", e.getMessage());
        throw e;
    }
}
```

## 🧪 测试用例

### 1. 成功场景测试

```java
@Test
void testValidateProcessNodeConfig_Success() {
    // 创建有效的配置
    DingTalkProcessNodeDTO validConfig = createValidProcessNodeConfig();
    ProcessConfigInfo processConfig = createProcessConfig();
    
    // 执行校验
    assertDoesNotThrow(() -> {
        validator.validateProcessNodeConfig(validConfig, processConfig);
    });
}
```

### 2. 失败场景测试

#### 空配置测试
```java
@Test
void testValidateProcessNodeConfig_NullProcessNodeConfig() {
    assertThrows(InvalidParamException.class, () -> {
        validator.validateProcessNodeConfig(null, processConfig);
    });
}
```

#### 节点ID不匹配测试
```java
@Test
void testValidateProcessNodeConfig_NodeIdMismatch() {
    DingTalkProcessNodeDTO mismatchedConfig = createValidProcessNodeConfig();
    mismatchedConfig.setNodeId("wrong_node_id");
    
    assertThrows(InvalidParamException.class, () -> {
        validator.validateProcessNodeConfig(mismatchedConfig, processConfig);
    });
}
```

#### 审批类型无效测试
```java
@Test
void testValidateProcessNodeConfig_InvalidApprovalType() {
    DingTalkProcessNodeDTO invalidConfig = createValidProcessNodeConfig();
    Map<String, Object> properties = new HashMap<>(invalidConfig.getProperties());
    properties.put("approvalType", "invalid_type");
    invalidConfig.setProperties(properties);
    
    assertThrows(InvalidParamException.class, () -> {
        validator.validateProcessNodeConfig(invalidConfig, processConfig);
    });
}
```

## ⚠️ 校验规则详解

### 1. 节点结构校验规则

```java
// 节点ID必须完全匹配
Set<String> submittedNodeIds = collectAllNodeIds(submittedConfig);
Set<String> definedNodeIds = collectAllNodeIds(definedConfig);
if (!submittedNodeIds.equals(definedNodeIds)) {
    throw new InvalidParamException("流程节点结构不匹配");
}
```

### 2. 审批人范围校验规则

```java
// 如果定义了审批人范围，则校验提交的审批人是否在允许范围内
List<String> definedApprovers = extractApproverIds(definedNode);
List<String> submittedApprovers = extractApproverIds(submittedNode);

if (!CollectionUtils.isEmpty(definedApprovers)) {
    for (String submittedApprover : submittedApprovers) {
        if (!definedApprovers.contains(submittedApprover)) {
            throw new InvalidParamException("审批人不在允许范围内");
        }
    }
}
```

### 3. 条件表达式校验规则

```java
// 校验条件字段是否在允许范围内
List<String> definedConditionFields = extractConditionFields(definedNode);
List<String> submittedConditionFields = extractConditionFields(submittedNode);

if (!CollectionUtils.isEmpty(definedConditionFields)) {
    for (String submittedField : submittedConditionFields) {
        if (!definedConditionFields.contains(submittedField)) {
            throw new InvalidParamException("条件字段不在允许范围内");
        }
    }
}
```

## 🔍 错误处理

### 1. 异常类型

- **InvalidParamException**：参数校验失败
- **RuntimeException**：系统异常（如JSON解析失败）

### 2. 错误信息格式

```java
// 节点类型不匹配
"节点[node1]类型不匹配，期望：APPROVER，实际：ROUTE"

// 审批人超出范围
"节点[node1]审批人[user999]不在允许范围内，允许的审批人：[user123, user456]"

// 条件字段无效
"节点[node2]条件字段[invalidField]不在允许范围内，允许的字段：[amount, reason]"
```

### 3. 日志记录

```java
log.info("开始校验钉钉流程节点配置");
log.info("钉钉流程节点配置校验通过");
log.error("钉钉流程节点配置校验失败", e);
```

## 🚀 扩展功能

### 1. 自定义校验规则

可以通过继承 `DingTalkProcessNodeValidator` 来添加自定义校验规则：

```java
@Component
public class CustomProcessNodeValidator extends DingTalkProcessNodeValidator {
    
    @Override
    protected void validateConditionValueRanges(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 添加自定义的值范围校验逻辑
        super.validateConditionValueRanges(submittedNode, definedNode);
        
        // 自定义业务规则校验
        validateBusinessRules(submittedNode, definedNode);
    }
    
    private void validateBusinessRules(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 实现具体的业务规则校验
    }
}
```

### 2. 数值范围校验

```java
private void validateNumericRanges(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
    // 校验金额范围
    if (isAmountField(submittedNode)) {
        validateAmountRange(submittedNode, definedNode);
    }
    
    // 校验数量范围
    if (isQuantityField(submittedNode)) {
        validateQuantityRange(submittedNode, definedNode);
    }
}
```

### 3. 枚举值校验

```java
private void validateEnumValues(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
    // 校验状态枚举
    if (isStatusField(submittedNode)) {
        validateStatusEnum(submittedNode, definedNode);
    }
    
    // 校验类型枚举
    if (isTypeField(submittedNode)) {
        validateTypeEnum(submittedNode, definedNode);
    }
}
```

## 📊 性能优化

### 1. 缓存机制

```java
@Cacheable(value = "processConfig", key = "#processConfig.processDefinition.id")
public void validateProcessNodeConfig(DingTalkProcessNodeDTO processNodeConfig, ProcessConfigInfo processConfig) {
    // 校验逻辑
}
```

### 2. 异步校验

```java
@Async
public CompletableFuture<Void> validateProcessNodeConfigAsync(DingTalkProcessNodeDTO processNodeConfig, ProcessConfigInfo processConfig) {
    validateProcessNodeConfig(processNodeConfig, processConfig);
    return CompletableFuture.completedFuture(null);
}
```

## 🔧 配置说明

### 1. 必需属性配置

```java
private Set<String> getRequiredProperties(DingTalkNodeTypeEnum nodeType) {
    Set<String> requiredProps = new HashSet<>();
    
    switch (nodeType) {
        case APPROVER:
            requiredProps.add("approvalType");
            requiredProps.add("actType");
            break;
        case ROUTE:
            requiredProps.add("conditions");
            break;
        // ... 其他节点类型
    }
    
    return requiredProps;
}
```

### 2. 有效值配置

```java
// 审批类型有效值
String[] validApprovalTypes = {"user", "role", "department", "common"};

// 逻辑操作符有效值
String[] validLogics = {"eq", "ne", "gt", "ge", "lt", "le", "in", "notIn", "like", "notLike"};
```

## 📈 监控和告警

### 1. 校验统计

```java
@Component
public class ProcessNodeValidationMetrics {
    
    private final MeterRegistry meterRegistry;
    
    public void recordValidationSuccess() {
        meterRegistry.counter("process.node.validation.success").increment();
    }
    
    public void recordValidationFailure(String reason) {
        meterRegistry.counter("process.node.validation.failure", "reason", reason).increment();
    }
}
```

### 2. 告警配置

```java
@EventListener
public void handleValidationFailure(ValidationFailureEvent event) {
    if (event.getFailureCount() > 10) {
        // 发送告警
        alertService.sendAlert("流程节点校验失败次数过多", event.getDetails());
    }
}
```

## 🎯 最佳实践

### 1. 校验顺序

1. 基础校验（空值、格式）
2. 结构校验（节点ID、类型、名称）
3. 配置校验（属性、值范围）
4. 业务校验（审批人、条件）

### 2. 错误处理

- 提供清晰的错误信息
- 记录详细的日志
- 支持错误恢复机制

### 3. 性能考虑

- 避免重复解析JSON
- 使用缓存机制
- 异步处理复杂校验

### 4. 扩展性

- 支持自定义校验规则
- 插件化校验器
- 配置化校验参数

## 📚 总结

钉钉流程节点配置校验器提供了全面的校验功能，确保前端传入的配置与低代码定义的流程配置保持一致。通过严格的校验规则，可以有效防止配置错误、越权操作和业务逻辑异常。

该校验器具有良好的扩展性和可维护性，可以根据业务需求进行定制和优化。
