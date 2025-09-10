# Flowable 全局监听器使用指南

## 概述

本文档说明了如何在 `code-wave-process` 中使用 Flowable 全局监听器来监听所有流程事件，无需在 BPMN 文件中配置监听器。

## 架构设计

### 全局监听器优势

1. **统一管理** - 所有流程事件在一个地方处理
2. **无需配置** - 不需要在每个 BPMN 文件中配置监听器
3. **自动生效** - 对所有流程实例自动生效
4. **易于维护** - 监听器逻辑集中管理

### 监听器类型

- **GlobalFlowableEventListener** - 全局事件监听器
- **ProcessTaskListener** - 任务事件处理器
- **ProcessExecutionListener** - 流程执行事件处理器

## 实现方案

### 1. 全局监听器

```java
@Component
public class GlobalFlowableEventListener implements FlowableEventListener {
    
    @Override
    public void onEvent(FlowableEvent event) {
        // 根据事件类型分发处理
        String eventType = event.getType().toString();
        if ("TASK_CREATED".equals(eventType)) {
            handleTaskCreated(event);
        } else if ("TASK_COMPLETED".equals(eventType)) {
            handleTaskCompleted(event);
        }
        // ... 其他事件处理
    }
}
```

### 2. 自动注册

```java
@Configuration
public class FlowableListenerConfig {
    
    @Bean
    public CommandLineRunner configureGlobalListeners(ProcessEngine processEngine) {
        return new CommandLineRunner() {
            @Override
            public void run(String... args) throws Exception {
                // 注册全局事件监听器
                FlowableEventDispatcher eventDispatcher = 
                    processEngine.getProcessEngineConfiguration().getEventDispatcher();
                eventDispatcher.addEventListener(globalFlowableEventListener);
            }
        };
    }
}
```

## 支持的事件类型

### 任务事件

| 事件类型 | 描述 | 处理逻辑 |
|---------|------|---------|
| TASK_CREATED | 任务创建 | 发送钉钉通知，创建待办 |
| TASK_COMPLETED | 任务完成 | 发送完成通知，完成待办 |
| TASK_ASSIGNED | 任务分配 | 发送分配通知 |
| TASK_OWNER_CHANGED | 所有者变更 | 发送转交通知 |
| TASK_DELEGATION_CHANGED | 委派变更 | 发送委派通知 |
| TASK_DELETED | 任务删除 | 发送删除通知，取消待办 |

### 流程实例事件

| 事件类型 | 描述 | 处理逻辑 |
|---------|------|---------|
| PROCESS_INSTANCE_STARTED | 流程启动 | 更新状态，发送启动通知 |
| PROCESS_INSTANCE_COMPLETED | 流程完成 | 更新状态，发送完成通知 |
| PROCESS_INSTANCE_CANCELLED | 流程取消 | 更新状态，发送取消通知 |

### 活动事件

| 事件类型 | 描述 | 处理逻辑 |
|---------|------|---------|
| ACTIVITY_STARTED | 活动开始 | 记录活动流转日志 |
| ACTIVITY_COMPLETED | 活动完成 | 记录活动完成日志 |
| ACTIVITY_CANCELLED | 活动取消 | 记录活动取消日志 |

## 使用方式

### 1. 自动生效

全局监听器会在应用启动时自动注册，无需额外配置：

```java
// 应用启动时自动注册
@SpringBootApplication
public class CodeWaveProcessApplication {
    public static void main(String[] args) {
        SpringApplication.run(CodeWaveProcessApplication.class, args);
    }
}
```

### 2. 事件处理流程

```mermaid
graph TD
    A[Flowable 事件发生] --> B[GlobalFlowableEventListener]
    B --> C{事件类型判断}
    C -->|任务事件| D[ProcessTaskListener]
    C -->|流程事件| E[ProcessExecutionListener]
    D --> F[发送钉钉通知]
    D --> G[更新待办状态]
    E --> H[更新流程状态]
    E --> I[发送流程通知]
```

### 3. 自定义处理逻辑

如果需要添加自定义事件处理，可以修改 `GlobalFlowableEventListener`：

```java
@Override
public void onEvent(FlowableEvent event) {
    String eventType = event.getType().toString();
    
    // 添加自定义事件处理
    if ("CUSTOM_EVENT".equals(eventType)) {
        handleCustomEvent(event);
    }
    // ... 其他事件处理
}

private void handleCustomEvent(FlowableEvent event) {
    // 自定义处理逻辑
    log.info("处理自定义事件：{}", event);
}
```

## 配置说明

### 1. 监听器配置

```yaml
# application.yml
flowable:
  # 启用事件监听
  event-listeners:
    enabled: true
  # 监听器异常处理
  listener-fail-on-exception: false
```

### 2. 日志配置

```yaml
logging:
  level:
    com.sf.process.listener: DEBUG
    org.flowable: INFO
```

## 监控和调试

### 1. 事件日志

```java
// 启用调试日志查看事件
log.debug("收到 Flowable 事件：{}", event.getType());
```

### 2. 性能监控

```java
// 添加性能监控
@Override
public void onEvent(FlowableEvent event) {
    long startTime = System.currentTimeMillis();
    try {
        // 事件处理逻辑
    } finally {
        long duration = System.currentTimeMillis() - startTime;
        log.debug("事件处理耗时：{}ms，事件类型：{}", duration, event.getType());
    }
}
```

## 注意事项

### 1. 异常处理

- 监听器异常不会影响流程执行（`isFailOnException() = false`）
- 建议在监听器中添加 try-catch 处理异常

### 2. 性能考虑

- 监听器会处理所有事件，注意性能影响
- 可以添加事件过滤逻辑减少不必要的处理

### 3. 事务处理

- 监听器在流程事务中执行
- 避免在监听器中执行长时间操作

## 扩展功能

### 1. 事件过滤

```java
@Override
public void onEvent(FlowableEvent event) {
    // 只处理特定流程的事件
    if (isTargetProcess(event)) {
        // 处理事件
    }
}

private boolean isTargetProcess(FlowableEvent event) {
    String processDefinitionKey = getEventProperty(event, "processDefinitionKey", String.class);
    return "approvalProcess".equals(processDefinitionKey);
}
```

### 2. 条件处理

```java
@Override
public void onEvent(FlowableEvent event) {
    // 根据流程变量决定是否处理
    Map<String, Object> variables = getEventProperty(event, "variables", Map.class);
    if (Boolean.TRUE.equals(variables.get("enableNotification"))) {
        // 处理事件
    }
}
```

## 总结

通过使用 Flowable 全局监听器，`code-wave-process` 实现了：

1. ✅ **统一事件处理** - 所有流程事件在一个地方管理
2. ✅ **自动通知发送** - 任务和流程状态变更自动发送钉钉通知
3. ✅ **待办管理** - 自动创建、更新、完成钉钉待办
4. ✅ **状态同步** - 流程状态与业务数据自动同步
5. ✅ **易于维护** - 监听器逻辑集中，便于修改和扩展

**版本**: 6.2.0  
**状态**: 生产就绪 🎉
