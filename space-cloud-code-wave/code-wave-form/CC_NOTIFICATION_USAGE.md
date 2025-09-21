# 抄送通知功能使用说明

## 概述

抄送通知功能已集成到 `GlobalFlowableEventListener` 中，当流程经过抄送节点时，会自动向指定用户发送抄送通知。

## 功能特性

### 1. 自动检测抄送节点
系统会自动检测以下类型的活动节点作为抄送节点：
- 活动ID包含：`cc`、`copy`、`抄送`、`notification`、`notify`
- 活动名称包含：`抄送`、`通知`、`cc`、`copy`、`notification`、`notify`

### 2. 多种抄送接收人配置方式

#### 方式一：通过流程变量配置
在流程启动时设置以下任一变量名：
```java
// 支持的变量名
"ccUsers", "ccUserIds", "copyToUsers", "copyToUserIds", 
"抄送用户", "抄送用户ID", "cc_receivers", "cc_receiver_ids"

// 支持的变量值格式
// 1. 字符串格式（逗号分隔）
execution.setVariable("ccUsers", "123,456,789");

// 2. 数字格式（单个用户）
execution.setVariable("ccUserIds", 123L);

// 3. 列表格式
List<Long> userIds = Arrays.asList(123L, 456L, 789L);
execution.setVariable("ccUsers", userIds);
```

#### 方式二：通过活动ID配置
活动ID格式：`cc_用户ID1_用户ID2_用户ID3`
示例：`cc_123_456_789`

#### 方式三：通过活动名称配置
活动名称格式：`抄送用户123,456,789` 或 `通知用户123`
系统会自动提取数字部分作为用户ID。

### 3. 通知消息内容
抄送通知消息包含以下信息：
- 审批编号
- 申请人
- 当前节点
- 抄送时间

## 使用示例

### 1. 在BPMN流程中配置抄送节点

```xml
<!-- 服务任务节点作为抄送节点 -->
<serviceTask id="cc_notification" name="抄送通知" 
             flowable:class="com.sf.form.service.NotificationService">
</serviceTask>

<!-- 或者使用活动ID包含抄送标识 -->
<serviceTask id="cc_123_456" name="抄送节点">
</serviceTask>
```

### 2. 在流程启动时设置抄送用户

```java
// 启动流程时设置抄送用户
Map<String, Object> variables = new HashMap<>();
variables.put("ccUsers", "123,456,789"); // 抄送用户ID列表
runtimeService.startProcessInstanceByKey("processKey", businessKey, variables);
```

### 3. 在流程执行过程中动态设置抄送用户

```java
// 在流程执行过程中设置抄送用户
execution.setVariable("ccUsers", Arrays.asList(123L, 456L, 789L));
```

## 配置说明

### 1. 默认抄送接收人配置
当无法从活动信息中解析出接收人时，可以在 `GlobalFlowableEventListener.getDefaultCcReceivers()` 方法中配置默认接收人：

```java
private List<Long> getDefaultCcReceivers(String activityId, String activityName) {
    List<Long> defaultReceivers = new ArrayList<>();
    
    // 根据活动类型配置不同的默认接收人
    if (activityId != null) {
        if (activityId.contains("manager")) {
            defaultReceivers.add(123L); // 经理用户ID
        } else if (activityId.contains("admin")) {
            defaultReceivers.add(456L); // 管理员用户ID
        }
    }
    
    return defaultReceivers;
}
```

### 2. 抄送节点识别规则配置
可以在 `GlobalFlowableEventListener.isCcActivity()` 方法中自定义抄送节点的识别规则：

```java
private boolean isCcActivity(String activityId, String activityName) {
    // 自定义识别规则
    if (activityId != null) {
        String lowerActivityId = activityId.toLowerCase();
        if (lowerActivityId.contains("custom_cc")) {
            return true;
        }
    }
    // ... 其他规则
    return false;
}
```

## 日志监控

系统会记录详细的抄送通知日志：

```
INFO  - 检测到抄送节点完成，触发抄送通知，活动ID：cc_123_456，活动名称：抄送通知
INFO  - 抄送通知发送成功，审批记录ID：123456，抄送人数：2
INFO  - 抄送通知处理完成，流程实例ID：proc_inst_001，抄送人数：2
```

## 注意事项

1. **审批记录验证**：系统会验证审批记录是否存在且包含卡片数据，如果验证失败会跳过抄送通知。

2. **接收人验证**：如果没有找到抄送接收人，系统会记录警告日志并跳过发送。

3. **异常处理**：抄送通知过程中的异常不会影响流程的正常执行。

4. **性能考虑**：抄送通知是异步处理的，不会阻塞流程执行。

## 扩展功能

### 1. 自定义抄送消息模板
可以在 `NotificationService.buildCcNotificationMessage()` 方法中自定义消息模板。

### 2. 多种通知方式
除了钉钉卡片通知，还可以扩展支持邮件、短信等多种通知方式。

### 3. 抄送历史记录
可以扩展功能记录抄送历史，便于后续查询和统计。

## 故障排查

### 1. 抄送通知未发送
- 检查活动ID或活动名称是否包含抄送标识
- 检查流程变量中是否设置了抄送用户
- 查看日志确认是否检测到抄送节点

### 2. 抄送接收人为空
- 检查流程变量格式是否正确
- 检查活动ID或活动名称中是否包含有效的用户ID
- 检查默认抄送接收人配置

### 3. 通知发送失败
- 检查审批记录是否存在
- 检查卡片数据是否完整
- 查看详细的错误日志
