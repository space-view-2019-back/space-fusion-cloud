# Flowable 钉钉通知和待办集成使用说明

## 概述

本文档说明了如何在 code-wave-process 中使用 Flowable 监听器来实现钉钉通知和待办功能。

## 实现方案

### 1. 架构设计

```
Flowable 流程引擎
    ↓ (事件触发)
FlowableCallbackHandlerImpl (回调处理器)
    ↓ (调用监听器)
ProcessTaskListener (任务监听器)
ProcessExecutionListener (执行监听器)
    ↓ (发送消息)
ProcessNotificationProducerImpl (通知生产者)
    ↓ (MQ 消息)
DingCardMsgConsumer (钉钉消息消费者)
    ↓ (发送通知)
钉钉用户
```

### 2. 核心组件

#### ProcessTaskListener (任务监听器)
- 处理用户任务的创建、完成、转交、委派等事件
- 主要方法：
  - `handleTaskCreated()` - 任务创建时发送通知和创建待办
  - `handleTaskCompleted()` - 任务完成时发送通知和完成待办
  - `handleTaskAssignment()` - 任务分配变更时发送通知
  - `handleTaskDelete()` - 任务删除时发送通知和取消待办

#### ProcessExecutionListener (执行监听器)
- 处理流程实例开始、结束，或经过某个节点时的事件
- 主要方法：
  - `handleProcessStart()` - 流程启动时发送通知
  - `handleProcessEnd()` - 流程结束时发送通知
  - `handleActivityTake()` - 活动流转时发送通知

#### ProcessNotificationProducerImpl (通知生产者)
- 负责构建和发送钉钉卡片消息
- 支持多种通知类型：任务通知、流程通知、自定义通知等
- 使用 RocketMQ 发送消息到 `topic_ding_card_msg` 主题

## 使用方式

### 1. 在 BPMN 文件中配置监听器（推荐）

在流程定义文件中配置监听器：

```xml
<process id="approvalProcess" name="审批流程">
  <!-- 流程级执行监听器 -->
  <extensionElements>
    <flowable:executionListener event="start" 
        expression="${processExecutionListener.handleProcessStart(execution.processInstanceId, execution.processInstanceBusinessKey)}"/>
    <flowable:executionListener event="end" 
        expression="${processExecutionListener.handleProcessEnd(execution.processInstanceId, execution.processInstanceBusinessKey, 'COMPLETED')}"/>
  </extensionElements>
  
  <startEvent id="start"/>
  
  <userTask id="approvalTask" name="审批任务">
    <!-- 任务级监听器 -->
    <extensionElements>
      <flowable:taskListener event="create" 
          expression="${processTaskListener.handleTaskCreated(task.processInstanceId, task.id, task.name, task.assignee)}"/>
      <flowable:taskListener event="complete" 
          expression="${processTaskListener.handleTaskCompleted(task.processInstanceId, task.id, task.name, task.assignee, 'APPROVED')}"/>
      <flowable:taskListener event="assignment" 
          expression="${processTaskListener.handleTaskAssignment(task.processInstanceId, task.id, task.name, task.assignee, '')}"/>
    </extensionElements>
  </userTask>
  
  <endEvent id="end"/>
</process>
```

### 2. 通过代码调用监听器

在 `FlowableCallbackHandlerImpl` 中已经集成了监听器调用：

```java
@Override
public void onTaskCreated(String processInstanceId, String taskId, String taskName, String assignee) {
    // 调用任务监听器处理任务创建
    processTaskListener.handleTaskCreated(processInstanceId, taskId, taskName, assignee);
}

@Override
public void onProcessStarted(String processInstanceId, String businessKey) {
    // 调用执行监听器处理流程启动
    processExecutionListener.handleProcessStart(processInstanceId, businessKey);
}
```

### 3. 直接调用通知生产者

也可以直接调用通知生产者发送消息：

```java
@Autowired
private IProcessNotificationProducer processNotificationProducer;

// 发送任务创建通知
processNotificationProducer.sendTaskCreatedNotification(
    approvalRecord, taskId, taskName, assigneeId);

// 发送流程启动通知
processNotificationProducer.sendProcessStartedNotification(approvalRecord);

// 创建钉钉待办
String todoId = processNotificationProducer.createDingTalkTodo(
    approvalRecord, taskId, taskName, assigneeId, dueTime);
```

## 配置说明

### 1. 系统代码配置

已在 `SystemCodeEnum` 中添加了 `CODE_WAVE_PROCESS` 枚举：

```java
/**
 * 代码波流程审批
 */
CODE_WAVE_PROCESS(7,"space-cloud-code-wave"),
```

### 2. MQ 主题配置

使用现有的钉钉消息主题：
- 主题：`topic_ding_card_msg`
- 消费者组：`consumer_ding_card_msg_group`

### 3. 钉钉重定向配置

使用 `DingCardRedirectEnum.PROCESS_APPLY` 重定向类型。

## 消息格式

### 钉钉卡片消息示例

```json
{
  "cardType": "NOTIFY_CARD",
  "cardInfoMap": {
    "title": "流程审批通知",
    "content": "您有新的审批任务：审批任务\n流程实例ID：proc_123\n业务类型：LOW_CODE_BUSINESS\n申请时间：2025-01-01 10:00:00",
    "task_name": "审批任务",
    "task_id": "task_456",
    "process_id": "proc_123",
    "notification_type": "TASK_CREATED"
  },
  "receiverUserIds": [1001],
  "systemCode": "CODE_WAVE_PROCESS",
  "dataId": 789,
  "redirect": "PROCESS_APPLY"
}
```

## 测试验证

### 1. 单元测试

```java
@SpringBootTest
class ProcessTaskListenerTest {
    
    @Autowired
    private ProcessTaskListener processTaskListener;
    
    @Test
    void testHandleTaskCreated() {
        // 测试任务创建通知
        processTaskListener.handleTaskCreated(
            "proc_123", "task_456", "审批任务", "1001");
    }
}
```

### 2. 集成测试

```java
@SpringBootTest
class FlowableCallbackHandlerTest {
    
    @Autowired
    private IFlowableCallbackHandler callbackHandler;
    
    @Test
    void testProcessStartCallback() {
        // 测试流程启动回调
        callbackHandler.onProcessStarted("proc_123", "bus_456");
    }
}
```

### 3. 端到端测试

1. 启动流程实例
2. 验证钉钉消息发送
3. 验证待办事项创建
4. 完成任务并验证通知

## 注意事项

### 1. 监听器配置
- 监听器需要在 BPMN 文件中正确配置才能生效
- 使用表达式方式调用 Spring Bean 方法

### 2. 异常处理
- 监听器中的异常不会影响流程执行
- 需要记录详细的错误日志

### 3. 性能考虑
- 监听器中的操作应该尽量轻量
- 避免在监听器中执行耗时操作

### 4. 幂等性
- 通知发送应该考虑幂等性
- 避免重复发送相同通知

## 扩展功能

### 1. 自定义通知模板
可以根据业务类型使用不同的通知模板：

```java
// 在 ProcessNotificationProducerImpl 中
private String buildCustomNotificationContent(BProcessApprovalRecord record, String eventType) {
    // 根据业务类型选择不同模板
    switch (record.getBusType()) {
        case LOW_CODE_BUSINESS:
            return buildLowCodeNotification(record, eventType);
        case CONTRACT_APPROVAL:
            return buildContractNotification(record, eventType);
        default:
            return buildDefaultNotification(record, eventType);
    }
}
```

### 2. 批量通知
支持批量发送通知：

```java
List<Map<String, Object>> notifications = new ArrayList<>();
// 构建通知列表
Map<String, Object> result = processNotificationProducer.batchSendNotifications(notifications);
```

### 3. 通知历史记录
可以添加通知发送历史记录功能：

```java
// 在发送通知后记录历史
private void recordNotificationHistory(String processInstanceId, String eventType, 
                                     List<Long> receiverUserIds, boolean success) {
    // 保存到数据库
}
```

## 故障排查

### 1. 监听器未触发
- 检查 BPMN 文件中的监听器配置
- 检查 Spring Bean 是否正确注册
- 查看日志确认监听器是否被调用

### 2. 通知未发送
- 检查 MQ 连接是否正常
- 检查钉钉配置是否正确
- 查看 `DingCardMsgConsumer` 日志

### 3. 待办未创建
- 检查钉钉 API 调用
- 检查用户权限
- 查看待办创建日志

## 总结

通过以上实现，code-wave-process 已经具备了完整的 Flowable 钉钉通知和待办功能：

1. **任务监听器** - 处理任务生命周期事件
2. **执行监听器** - 处理流程生命周期事件  
3. **通知生产者** - 发送钉钉卡片消息
4. **待办管理** - 创建、完成、取消待办事项
5. **MQ 集成** - 使用 RocketMQ 发送消息
6. **配置灵活** - 支持 BPMN 配置和代码调用

这个方案简单易用，不需要复杂的 JavaDelegate 配置，通过监听器的方式实现了流程变更时的钉钉通知和待办功能。
