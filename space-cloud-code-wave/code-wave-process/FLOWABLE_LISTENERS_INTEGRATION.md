# Flowable 监听器集成说明

## 概述

本文档说明了如何在 code-wave-process 中集成 Flowable 监听器来实现钉钉通知和待办功能。

## 架构设计

### 监听器类型

1. **任务监听器 (ProcessTaskListener)**
   - 处理用户任务的创建、完成、转交、委派等事件
   - 事件类型：create, complete, assignment, delete

2. **执行监听器 (ProcessExecutionListener)**
   - 处理流程实例开始、结束，或经过某个节点时的事件
   - 事件类型：start, end, take

### 通知机制

- 使用 RocketMQ 发送钉钉卡片消息
- 消息主题：`topic_ding_card_MSG`
- 消费者：`DingCardMsgConsumer`（在 space-fusion-basic 中）

## 实现方案

### 1. 监听器实现

#### ProcessTaskListener
```java
@Component
public class ProcessTaskListener implements TaskListener {
    // 处理任务创建、完成、分配变更等事件
    // 发送钉钉通知和创建待办
}
```

#### ProcessExecutionListener
```java
@Component
public class ProcessExecutionListener implements ExecutionListener {
    // 处理流程启动、结束、节点流转等事件
    // 发送流程状态通知
}
```

### 2. 通知生产者

#### IProcessNotificationProducer
```java
public interface IProcessNotificationProducer {
    // 发送各种类型的通知
    void sendTaskCreatedNotification(...);
    void sendTaskCompletedNotification(...);
    void sendProcessStartedNotification(...);
    // ... 其他通知方法
}
```

### 3. 消息发送

使用现有的钉钉消息机制：
- 构建 `DingCardNotifyBO` 对象
- 通过 `IRocketMQService` 发送到 `TOPIC_DING_CARD_MSG` 主题
- 由 `DingCardMsgConsumer` 消费并发送钉钉消息

## 配置方式

### 1. BPMN 文件配置（推荐）

在流程定义文件中配置监听器：

```xml
<process id="approvalProcess" name="审批流程">
  <!-- 流程级执行监听器 -->
  <extensionElements>
    <flowable:executionListener event="start" class="com.sf.process.listener.ProcessExecutionListener"/>
    <flowable:executionListener event="end" class="com.sf.process.listener.ProcessExecutionListener"/>
  </extensionElements>
  
  <startEvent id="start"/>
  
  <userTask id="approvalTask" name="审批任务">
    <!-- 任务级监听器 -->
    <extensionElements>
      <flowable:taskListener event="create" class="com.sf.process.listener.ProcessTaskListener"/>
      <flowable:taskListener event="complete" class="com.sf.process.listener.ProcessTaskListener"/>
      <flowable:taskListener event="assignment" class="com.sf.process.listener.ProcessTaskListener"/>
    </extensionElements>
  </userTask>
  
  <endEvent id="end"/>
</process>
```

### 2. 编程方式配置

通过 `FlowableListenerConfig` 配置全局监听器：

```java
@Configuration
public class FlowableListenerConfig {
    @Bean
    public ProcessEngineConfiguration configureFlowableListeners(
            ProcessEngineConfiguration processEngineConfiguration) {
        // 注册全局监听器
        processEngineConfiguration.setTaskListeners(Map.of(
            "processTaskListener", processTaskListener
        ));
        return processEngineConfiguration;
    }
}
```

## 使用场景

### 1. 任务创建时
- 发送钉钉通知给分配人
- 创建钉钉待办事项
- 记录任务创建日志

### 2. 任务完成时
- 发送完成通知给申请人和相关审批人
- 完成钉钉待办事项
- 记录任务完成日志

### 3. 任务分配变更时
- 发送转交通知给新分配人
- 重新创建钉钉待办
- 记录分配变更日志

### 4. 流程启动时
- 发送流程启动通知给申请人
- 记录流程启动日志

### 5. 流程完成时
- 发送流程完成通知给所有参与者
- 记录流程完成日志

### 6. 流程取消时
- 发送流程取消通知
- 清理相关待办事项
- 记录取消原因

## 消息格式

### 钉钉卡片消息

```json
{
  "cardType": "NOTIFY_CARD",
  "cardInfoMap": {
    "title": "流程审批通知",
    "content": "您有新的审批任务：xxx",
    "task_name": "审批任务",
    "task_id": "task_123",
    "process_id": "process_456",
    "notification_type": "TASK_CREATED"
  },
  "receiverUserIds": [1001, 1002],
  "systemCode": "CODE_WAVE_PROCESS",
  "dataId": 789,
  "redirect": "PROCESS_APPLY"
}
```

## 待办事项

### 创建待办
```java
String todoId = processNotificationProducer.createDingTalkTodo(
    approvalRecord, taskId, taskName, assigneeId, dueTime);
```

### 完成待办
```java
processNotificationProducer.completeDingTalkTodo(todoId, assigneeId, result);
```

### 取消待办
```java
processNotificationProducer.cancelDingTalkTodo(todoId, assigneeId, reason);
```

## 注意事项

1. **监听器注册**：监听器需要在 BPMN 文件中正确配置才能生效
2. **异常处理**：监听器中的异常不会影响流程执行，但需要记录日志
3. **性能考虑**：监听器中的操作应该尽量轻量，避免阻塞流程执行
4. **幂等性**：通知发送应该考虑幂等性，避免重复发送
5. **配置验证**：确保钉钉配置正确，MQ 连接正常

## 测试验证

### 1. 单元测试
- 测试监听器各个事件的处理逻辑
- 测试通知发送功能
- 测试异常情况处理

### 2. 集成测试
- 测试完整的流程执行和通知发送
- 测试钉钉消息接收
- 测试待办事项创建和更新

### 3. 端到端测试
- 从流程启动到完成的全链路测试
- 验证钉钉端收到的消息和待办
- 验证各种异常场景的处理

## 扩展功能

### 1. 超时提醒
- 可以添加定时任务检查任务超时
- 发送超时提醒通知

### 2. 批量通知
- 支持批量发送通知
- 提高通知发送效率

### 3. 通知模板
- 支持自定义通知模板
- 根据业务类型使用不同模板

### 4. 通知历史
- 记录通知发送历史
- 支持通知重发功能
