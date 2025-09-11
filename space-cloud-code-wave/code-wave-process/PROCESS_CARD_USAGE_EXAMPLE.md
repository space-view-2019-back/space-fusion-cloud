# 流程卡片使用示例

## 概述

本文档展示了如何使用更新后的流程卡片消息服务，该服务现在使用 `DingCardNotifyBO#makeProcess` 方法，并且 `cardInfoMap` 使用中文key。

## 核心变更

### 1. 使用 DingCardNotifyBO#makeProcess

**之前**：
```java
DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeCustom(
    SystemCodeEnum.CODE_WAVE_PROCESS,
    cardParamsMap,
    cardJsonParamsMap,
    receiverUserIds,
    approvalRecord.getId(),
    getCardIdByBusType(processConfig.getBusType())
);
```

**现在**：
```java
DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
    SystemCodeEnum.CODE_WAVE_PROCESS,
    cardInfoMap,
    receiverUserIds,
    approvalRecord.getId()
);
```

### 2. 使用中文key的cardInfoMap，但status和status_image使用英文key

**之前**：
```java
Map<String, String> cardParamsMap = new HashMap<>();
cardParamsMap.put("out_id", approvalRecord.getId().toString());
cardParamsMap.put("system", "代码波流程系统");
cardParamsMap.put("notify_type", processConfig.getProcessName());
cardParamsMap.put("status", approvalRecord.getStatus().getDesc());
cardParamsMap.put("status_image", getStatusImage(approvalRecord.getStatus()));
```

**现在**：
```java
Map<String, String> cardInfoMap = new HashMap<>();
cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
cardInfoMap.put("系统", "代码波流程系统");
cardInfoMap.put("通知类型", processConfig.getProcessName());

// 状态信息 - 使用英文key，通过SfProcessStatusEnum映射
SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
cardInfoMap.put("status", processStatus.getDesc());           // 英文key
cardInfoMap.put("status_image", processStatus.imageName());   // 英文key
```

### 3. 通过SfProcessStatusEnum映射获取状态图片

**之前**：
```java
private String getStatusImage(ProcessApprovalStatusEnum status) {
    switch (status) {
        case DRAFT: return "status_draft.png";
        case STARTED: return "status_started.png";
        // ... 更多状态
    }
}
```

**现在**：
```java
// 在 ProcessApprovalStatusEnum 中通过映射获取
public String imageName() {
    return toProcessStatus().imageName();
}

// 直接使用
SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
cardInfoMap.put("status_image", processStatus.imageName());
```

## 完整使用示例

### 1. 流程状态更新卡片

```java
@Service
@RequiredArgsConstructor
public class ProcessCardExampleService {
    
    private final ProcessCardMessageService cardMessageService;
    
    /**
     * 发送流程状态更新卡片
     */
    public void updateProcessStatus(String processInstanceId, ProcessApprovalStatusEnum status) {
        // 直接调用，内部使用 DingCardNotifyBO.makeUpdate
        cardMessageService.sendProcessStatusUpdateCard(processInstanceId, status);
    }
}
```

### 2. 流程通知卡片

```java
/**
 * 发送流程启动通知
 */
public void notifyProcessStarted(BProcessApprovalRecord approvalRecord, 
                                BProcessConfig processConfig,
                                List<Long> receiverUserIds) {
    // 内部使用 DingCardNotifyBO.makeProcess 和中文key的cardInfoMap
    cardMessageService.sendProcessNotificationCard(
        approvalRecord, 
        processConfig, 
        receiverUserIds, 
        "PROCESS_STARTED", 
        "流程已启动"
    );
}
```

### 3. 任务通知卡片

```java
/**
 * 发送任务创建通知
 */
public void notifyTaskCreated(BProcessApprovalRecord approvalRecord,
                             BProcessConfig processConfig,
                             List<Long> receiverUserIds,
                             String taskId,
                             String taskName) {
    // 内部使用 DingCardNotifyBO.makeProcess 和中文key的cardInfoMap
    cardMessageService.sendTaskNotificationCard(
        approvalRecord,
        processConfig,
        receiverUserIds,
        taskId,
        taskName,
        "TASK_CREATED"
    );
}
```

## 卡片信息Map示例

### 流程卡片信息Map

```java
Map<String, String> cardInfoMap = {
    "审批记录ID": "12345",
    "系统": "代码波流程系统",
    "通知类型": "低代码业务审批",
    "status": "流程中",                    // 英文key，通过SfProcessStatusEnum映射
    "status_image": "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/IN_PROGRESS1.png",
    "事件类型": "PROCESS_STARTED",
    "流程实例ID": "process_67890",
    "流程名称": "低代码业务审批",
    "业务类型": "低代码业务",
    "申请时间": "2025-01-01 10:30:00",
    "消息内容": "流程已启动"
}
```

### 任务卡片信息Map

```java
Map<String, String> cardInfoMap = {
    "审批记录ID": "12345",
    "系统": "代码波流程系统",
    "通知类型": "任务通知",
    "status": "流程中",                    // 英文key，通过SfProcessStatusEnum映射
    "status_image": "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/IN_PROGRESS1.png",
    "事件类型": "TASK_CREATED",
    "任务ID": "task_abc123",
    "任务名称": "审批任务",
    "流程实例ID": "process_67890",
    "流程名称": "低代码业务审批",
    "业务类型": "低代码业务",
    "申请时间": "2025-01-01 10:30:00"
}
```

## 状态图片URL示例

所有状态图片都通过SfProcessStatusEnum映射获取：

```java
// 草稿状态 -> 未开始
DRAFT.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/UN_START1.png"

// 已启动状态 -> 流程中
STARTED.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/IN_PROGRESS1.png"

// 审批中状态 -> 流程中
IN_PROGRESS.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/IN_PROGRESS1.png"

// 已完成状态 -> 已通过
COMPLETED.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/COMPLETED1.png"

// 已拒绝状态 -> 已拒绝
REJECTED.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/REJECTED1.png"

// 已撤销状态 -> 已撤销
CANCELLED.toProcessStatus().imageName() = "https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/REVOKED1.png"
```

## 在监听器中的使用

### ProcessExecutionListener 示例

```java
@Component
@RequiredArgsConstructor
public class ProcessExecutionListener {
    
    private final ProcessCardMessageService cardMessageService;
    
    @Override
    public void notify(DelegateExecution execution) {
        String eventName = execution.getEventName();
        String processInstanceId = execution.getProcessInstanceId();
        
        switch (eventName) {
            case FlowableEngineEventType.PROCESS_STARTED:
                handleProcessStart(processInstanceId, execution.getProcessBusinessKey());
                break;
            case FlowableEngineEventType.PROCESS_COMPLETED:
                handleProcessEnd(processInstanceId, execution.getProcessBusinessKey(), "COMPLETED");
                break;
            // ... 其他事件
        }
    }
    
    private void handleProcessStart(String processInstanceId, String businessKey) {
        // 获取审批记录和流程配置
        BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
        BProcessConfig processConfig = processConfigService.getByBusId(approvalRecord.getRefId());
        
        // 更新状态
        approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
        
        // 发送流程启动通知卡片
        List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, "PROCESS_STARTED");
        cardMessageService.sendProcessNotificationCard(
            approvalRecord, 
            processConfig, 
            receiverUserIds, 
            "PROCESS_STARTED", 
            "流程已启动"
        );
    }
}
```

## 优势总结

1. **简化API** - 使用 `makeProcess` 方法，无需复杂的参数配置
2. **中文友好** - 使用中文key，便于理解和维护
3. **状态映射** - 通过 `ProcessApprovalStatusEnum` 映射到 `SfProcessStatusEnum`
4. **英文状态key** - `status` 和 `status_image` 使用英文key，符合钉钉卡片规范
5. **状态图片集成** - 通过映射获取统一的状态图片URL
6. **统一管理** - 所有卡片发送逻辑集中在一个服务中
7. **易于扩展** - 可以轻松添加新的卡片字段和事件类型

## 注意事项

1. **状态图片** - 确保图片URL可访问，图片资源存在
2. **状态映射** - 确保 `ProcessApprovalStatusEnum` 到 `SfProcessStatusEnum` 的映射正确
3. **英文状态key** - `status` 和 `status_image` 必须使用英文key
4. **中文key** - 其他字段保持中文key的一致性，避免拼写错误
5. **异常处理** - 卡片发送失败不会影响流程执行
6. **性能考虑** - 使用异步发送，避免阻塞流程

**版本**: 6.3.0  
**状态**: 生产就绪 🎉
