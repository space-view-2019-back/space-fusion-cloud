# 流程卡片消息集成指南

## 概述

本文档介绍了流程监听器中的卡片消息发送功能，该功能参考了 `space-cloud-office-platform` 中的 `RProcessNodeServiceImpl#sendCardMessageIng` 方法实现。

## 架构设计

### 1. 核心组件

#### ProcessCardMessageService
统一的流程卡片消息服务，负责：
- 发送流程状态更新卡片
- 发送流程通知卡片
- 发送任务通知卡片
- 构建卡片参数和内容

#### 流程监听器
- **ProcessExecutionListener** - 处理流程实例事件
- **ProcessTaskListener** - 处理任务事件
- **GlobalFlowableEventListener** - 全局 Flowable 事件监听器

### 2. 卡片类型

#### 流程状态更新卡片
```java
// 用于更新已发送的卡片状态
cardMessageService.sendProcessStatusUpdateCard(processInstanceId, status);
```

#### 流程通知卡片
```java
// 用于发送新的流程通知
cardMessageService.sendProcessNotificationCard(approvalRecord, processConfig, receiverUserIds, eventType, message);
```

#### 任务通知卡片
```java
// 用于发送任务相关通知
cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, eventType);
```

## 实现细节

### 1. 卡片参数构建

#### 流程卡片参数（使用中文key）
```java
Map<String, String> cardInfoMap = new HashMap<>();
cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
cardInfoMap.put("系统", "代码波流程系统");
cardInfoMap.put("通知类型", processConfig.getProcessName());
cardInfoMap.put("状态", approvalRecord.getStatus().getDesc());
cardInfoMap.put("状态图片", approvalRecord.getStatus().imageName());
cardInfoMap.put("事件类型", eventType);
cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
cardInfoMap.put("流程名称", processConfig.getProcessName());
cardInfoMap.put("业务类型", getBusTypeDesc(processConfig.getBusType()));
cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
cardInfoMap.put("消息内容", message);
```

#### 任务卡片参数（使用中文key）
```java
Map<String, String> cardInfoMap = new HashMap<>();
cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
cardInfoMap.put("系统", "代码波流程系统");
cardInfoMap.put("通知类型", "任务通知");
cardInfoMap.put("状态", approvalRecord.getStatus().getDesc());
cardInfoMap.put("状态图片", approvalRecord.getStatus().imageName());
cardInfoMap.put("事件类型", eventType);
cardInfoMap.put("任务ID", taskId);
cardInfoMap.put("任务名称", taskName);
cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
cardInfoMap.put("流程名称", processConfig.getProcessName());
cardInfoMap.put("业务类型", getBusTypeDesc(processConfig.getBusType()));
cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
```

### 2. 卡片数据列表构建

#### 流程卡片数据
```java
List<CustomCardDataDTO> cardDataList = new ArrayList<>();
cardDataList.add(CustomCardDataDTO.makeDTO("icon_file", "流程名称", processConfig.getProcessName()));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_signal", "业务类型", getBusTypeDesc(processConfig.getBusType())));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_clock", "申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt())));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_play", "状态", "流程已启动"));
```

#### 任务卡片数据
```java
List<CustomCardDataDTO> cardDataList = new ArrayList<>();
cardDataList.add(CustomCardDataDTO.makeDTO("icon_task", "任务名称", taskName));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_file", "流程名称", processConfig.getProcessName()));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_signal", "业务类型", getBusTypeDesc(processConfig.getBusType())));
cardDataList.add(CustomCardDataDTO.makeDTO("icon_plus", "状态", "新任务已创建"));
```

### 3. 卡片发送机制

#### 使用 DingCardNotifyBO
```java
// 流程状态更新
DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeUpdate(cardInfoMap, Long.valueOf(processInstanceId));

// 流程/任务通知
DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
    SystemCodeEnum.CODE_WAVE_PROCESS,
    cardInfoMap,
    receiverUserIds,
    approvalRecord.getId()
);
```

#### 异步发送
```java
rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
```

## 事件处理流程

### 1. 流程启动事件
```java
public void handleProcessStart(String processInstanceId, String businessKey) {
    // 1. 获取审批记录
    BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
    
    // 2. 获取流程配置
    BProcessConfig processConfig = processConfigService.getByBusId(approvalRecord.getRefId());
    
    // 3. 更新审批记录状态
    approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
    
    // 4. 发送流程启动通知卡片
    List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, "PROCESS_STARTED");
    cardMessageService.sendProcessNotificationCard(approvalRecord, processConfig, receiverUserIds, "PROCESS_STARTED", "流程已启动");
}
```

### 2. 流程结束事件
```java
public void handleProcessEnd(String processInstanceId, String businessKey, String endState) {
    // 1. 获取审批记录和流程配置
    // 2. 确定流程结束状态
    ProcessApprovalStatusEnum finalStatus = determineProcessEndStatus(endState);
    
    // 3. 更新审批记录状态
    approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, finalStatus, null);
    
    // 4. 发送流程状态更新卡片
    cardMessageService.sendProcessStatusUpdateCard(processInstanceId, finalStatus);
    
    // 5. 发送流程结束通知卡片
    String endMessage = buildProcessEndMessage(finalStatus);
    List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, "PROCESS_ENDED");
    cardMessageService.sendProcessNotificationCard(approvalRecord, processConfig, receiverUserIds, "PROCESS_ENDED", endMessage);
}
```

### 3. 任务创建事件
```java
public void handleTaskCreated(String processInstanceId, String taskId, String taskName, String assignee) {
    // 1. 获取审批记录和流程配置
    // 2. 发送任务通知卡片
    List<Long> receiverUserIds = determineReceivers(approvalRecord, assignee, "TASK_CREATED");
    cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, "TASK_CREATED");
    
    // 3. 创建钉钉待办
    if (assignee != null && !assignee.trim().isEmpty()) {
        createDingTalkTodo(approvalRecord, taskId, taskName, Long.valueOf(assignee));
    }
}
```

## 配置说明

### 1. 卡片模板ID配置
```java
private Long getCardIdByBusType(ProcessBusTypeEnum busType) {
    switch (busType) {
        case LOW_CODE_BUSINESS:
            return 1001L; // 低代码业务卡片模板ID
        default:
            return 1000L; // 默认卡片模板ID
    }
}
```

### 2. 状态图片配置
```java
// 在 ProcessApprovalStatusEnum 中直接使用 imageName() 方法
public String imageName() {
    return String.format("https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/%s1.png", name());
}

// 使用方式
cardInfoMap.put("状态图片", approvalRecord.getStatus().imageName());
```

### 3. 业务类型描述配置
```java
private String getBusTypeDesc(ProcessBusTypeEnum busType) {
    switch (busType) {
        case LOW_CODE_BUSINESS:
            return "低代码业务";
        default:
            return "未知业务";
    }
}
```

## 使用示例

### 1. 基本使用
```java
@Autowired
private ProcessCardMessageService cardMessageService;

// 发送流程状态更新卡片
cardMessageService.sendProcessStatusUpdateCard("process_123", ProcessApprovalStatusEnum.COMPLETED);

// 发送流程通知卡片
List<Long> receiverUserIds = Arrays.asList(1001L, 1002L);
cardMessageService.sendProcessNotificationCard(approvalRecord, processConfig, receiverUserIds, "PROCESS_STARTED", "流程已启动");

// 发送任务通知卡片
cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, "task_456", "审批任务", "TASK_CREATED");
```

### 2. 在监听器中使用
```java
@Component
@RequiredArgsConstructor
public class CustomProcessListener {
    
    private final ProcessCardMessageService cardMessageService;
    
    public void onProcessEvent(String processInstanceId, String eventType) {
        // 处理流程事件
        // 发送相应的卡片通知
    }
}
```

## 注意事项

### 1. 数据一致性
- 确保审批记录和流程配置数据的一致性
- 使用 `refId` 字段关联流程配置，而不是 `busId`

### 2. 错误处理
- 所有卡片发送操作都有异常处理
- 发送失败不会影响流程执行

### 3. 性能考虑
- 使用异步发送避免阻塞流程执行
- 合理设置接收人列表，避免发送过多通知

### 4. 扩展性
- 卡片模板ID可以通过配置文件管理
- 支持根据业务类型自定义卡片内容
- 支持多种事件类型的卡片通知

## 总结

通过参考 `RProcessNodeServiceImpl#sendCardMessageIng` 的实现，我们创建了一个统一的流程卡片消息服务，支持：

1. ✅ **流程状态更新** - 实时更新已发送卡片的状态
2. ✅ **流程通知** - 发送流程启动、结束等事件通知
3. ✅ **任务通知** - 发送任务创建、完成、转交等事件通知
4. ✅ **使用 makeProcess** - 使用 `DingCardNotifyBO#makeProcess` 方法发送流程卡片
5. ✅ **中文key支持** - `cardInfoMap` 使用中文key，value为具体值
6. ✅ **状态图片集成** - 直接使用 `ProcessApprovalStatusEnum#imageName()` 获取状态图片
7. ✅ **统一管理** - 通过 ProcessCardMessageService 统一管理所有卡片发送逻辑
8. ✅ **灵活配置** - 支持根据业务类型和状态自定义卡片内容
9. ✅ **异步处理** - 使用 MQ 异步发送，不影响流程执行性能

## 状态映射关系

### ProcessApprovalStatusEnum → SfProcessStatusEnum 映射

**Flowable状态到业务状态的映射**：
```java
// 草稿状态
DRAFT -> UN_START (未开始)

// 进行中状态
STARTED -> IN_PROGRESS (流程中)
IN_PROGRESS -> IN_PROGRESS (流程中)
WAITING_CONDITION -> IN_PROGRESS (流程中)
WAITING_SIGNAL -> IN_PROGRESS (流程中)
WAITING_MESSAGE -> IN_PROGRESS (流程中)
WAITING_TIMER -> IN_PROGRESS (流程中)
SUSPENDED -> IN_PROGRESS (流程中)
ROLLBACK -> IN_PROGRESS (流程中)

// 最终状态
COMPLETED -> COMPLETED (已通过)
REJECTED -> REJECTED (已拒绝)
CANCELLED -> REVOKED (已撤销)
TERMINATED -> REVOKED (已撤销)
```

### 状态图片URL获取

**通过SfProcessStatusEnum获取状态图片**：
```java
// 在ProcessApprovalStatusEnum中
public String imageName() {
    return toProcessStatus().imageName();
}

// 使用方式
SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
String statusImageUrl = processStatus.imageName();
// 结果: https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/IN_PROGRESS1.png
```

### 卡片参数中的状态字段

**使用英文key的status和status_image**：
```java
Map<String, String> cardInfoMap = new HashMap<>();
// 其他中文key...
cardInfoMap.put("status", processStatus.getDesc());           // 英文key
cardInfoMap.put("status_image", processStatus.imageName());   // 英文key
```

**版本**: 6.3.0  
**状态**: 生产就绪 🎉
