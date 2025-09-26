# 流程取消发布功能使用指南

## 概述

`unpublishProcess` 方法用于取消发布已发布的流程配置，从 Flowable 引擎中移除流程部署，但保留数据库中的配置记录。

## 功能特性

### 1. 智能删除策略
- **检查活跃实例** - 自动检测是否有正在运行的流程实例
- **级联删除** - 如果有活跃实例，使用级联删除模式
- **安全删除** - 没有活跃实例时，直接删除部署

### 2. 状态管理
- **更新发布状态** - 将 `published` 字段设置为 `false`
- **清理部署ID** - 将 `deploymentId` 字段设置为 `null`
- **记录操作日志** - 记录操作人和操作时间

## 方法签名

```java
public Boolean unpublishProcess(Long id)
```

### 参数
- `id` - 流程配置ID

### 返回值
- `Boolean` - 操作是否成功

## 实现逻辑

### 1. 参数验证
```java
BProcessConfig processConfig = this.getById(id);
if (processConfig == null) {
    throw new InvalidParamException("流程配置不存在，ID：" + id);
}

if (!Boolean.TRUE.equals(processConfig.getPublished())) {
    throw new InvalidParamException("流程配置未发布，无需取消发布");
}
```

### 2. 删除流程部署
```java
if (StringUtils.hasText(processConfig.getDeploymentId())) {
    // 检查是否有活跃的流程实例
    boolean hasActiveInstances = flowableProcessService.hasActiveProcessInstances(processConfig.getBusId());
    if (hasActiveInstances) {
        // 使用级联删除，会同时删除相关的流程实例
        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), true);
    } else {
        // 没有活跃实例，直接删除部署
        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), false);
    }
}
```

### 3. 更新配置状态
```java
processConfig.setPublished(false);
processConfig.setDeploymentId(null);
processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
processConfig.setUpdateAt(LocalDateTime.now());
```

## 使用示例

### 1. 基本使用
```java
@Autowired
private IBProcessConfigService processConfigService;

// 取消发布流程配置
Long processConfigId = 123456L;
Boolean result = processConfigService.unpublishProcess(processConfigId);
if (result) {
    log.info("流程配置取消发布成功");
} else {
    log.error("流程配置取消发布失败");
}
```

### 2. 在控制器中使用
```java
@RestController
@RequestMapping("/api/process")
public class ProcessConfigController {
    
    @Autowired
    private IBProcessConfigService processConfigService;
    
    @PostMapping("/{id}/unpublish")
    public CommonResponse<Boolean> unpublishProcess(@PathVariable Long id) {
        try {
            Boolean result = processConfigService.unpublishProcess(id);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("取消发布流程失败", e);
            return CommonResponse.error("取消发布失败：" + e.getMessage());
        }
    }
}
```

### 3. 批量取消发布
```java
public void batchUnpublishProcesses(List<Long> processConfigIds) {
    for (Long id : processConfigIds) {
        try {
            processConfigService.unpublishProcess(id);
            log.info("流程配置取消发布成功，ID：{}", id);
        } catch (Exception e) {
            log.error("流程配置取消发布失败，ID：{}", id, e);
        }
    }
}
```

## 错误处理

### 1. 常见异常
- **流程配置不存在** - `InvalidParamException("流程配置不存在，ID：{id}")`
- **流程未发布** - `InvalidParamException("流程配置未发布，无需取消发布")`
- **删除部署失败** - `RuntimeException("取消发布失败，无法从引擎中删除部署: {error}")`

### 2. 异常处理示例
```java
try {
    Boolean result = processConfigService.unpublishProcess(processConfigId);
    return CommonResponse.success(result);
} catch (InvalidParamException e) {
    // 参数错误，返回400
    return CommonResponse.error(400, e.getMessage());
} catch (RuntimeException e) {
    // 系统错误，返回500
    return CommonResponse.error(500, e.getMessage());
}
```

## 注意事项

### 1. 数据一致性
- 取消发布后，流程配置仍保留在数据库中
- 只是从 Flowable 引擎中移除了部署
- 可以重新发布相同的配置

### 2. 活跃实例处理
- 如果有活跃的流程实例，会使用级联删除
- 级联删除会同时删除相关的流程实例
- 建议在业务低峰期进行取消发布操作

### 3. 权限控制
- 只有有权限的用户才能取消发布流程
- 建议添加权限验证逻辑

## 相关方法

### 1. 发布流程
```java
Boolean publishProcess(Long id)
```

### 2. 删除流程
```java
Boolean deleteProcess(Long id)
```

### 3. 检查活跃实例
```java
boolean hasActiveProcessInstances(Long busId)
```

## 日志记录

### 1. 操作日志
```
INFO  - 取消发布流程配置，配置ID：123456
INFO  - 从Flowable引擎删除流程部署，部署ID：deployment_123456_1640995200000
WARN  - 检测到活跃的流程实例，将使用级联删除模式，业务ID：789
INFO  - 流程部署删除成功，部署ID：deployment_123456_1640995200000
INFO  - 流程配置取消发布成功，配置ID：123456
```

### 2. 错误日志
```
ERROR - 从Flowable引擎删除流程部署失败，部署ID：deployment_123456_1640995200000
ERROR - 取消发布流程配置失败，配置ID：123456
```

## 测试建议

### 1. 单元测试
```java
@Test
public void testUnpublishProcess() {
    // 准备测试数据
    Long processConfigId = 123456L;
    BProcessConfig processConfig = createTestProcessConfig();
    processConfig.setPublished(true);
    processConfig.setDeploymentId("deployment_123456");
    
    // 执行测试
    Boolean result = processConfigService.unpublishProcess(processConfigId);
    
    // 验证结果
    assertTrue(result);
    assertFalse(processConfig.getPublished());
    assertNull(processConfig.getDeploymentId());
}
```

### 2. 集成测试
```java
@Test
public void testUnpublishProcessWithActiveInstances() {
    // 创建有活跃实例的流程配置
    // 执行取消发布
    // 验证级联删除是否生效
}
```

## 总结

`unpublishProcess` 方法提供了安全、智能的流程取消发布功能：

1. ✅ **智能删除** - 自动检测活跃实例并选择合适的删除策略
2. ✅ **状态管理** - 正确更新流程配置的发布状态
3. ✅ **错误处理** - 完善的异常处理和日志记录
4. ✅ **数据一致性** - 确保数据库和 Flowable 引擎状态一致
5. ✅ **操作安全** - 支持级联删除，避免数据不一致

**版本**: 6.3.0  
**状态**: 生产就绪 🎉
