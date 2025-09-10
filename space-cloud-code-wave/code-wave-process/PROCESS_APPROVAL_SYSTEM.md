# 流程审批系统完整架构

## 📋 系统概述

本系统是一个基于 **Flowable7** 流程引擎和 **钉钉集成** 的完整审批系统，主要服务于 `code-wave-form` 低代码表单，同时考虑了后续给其他服务使用的扩展性。

### 🎯 核心特性

- ✅ **支持主表和子表数据审批**
- ✅ **基于Flowable7状态的完整枚举管理**  
- ✅ **钉钉卡片消息和待办事项集成**
- ✅ **流程定义JSON与表单数据的匹配验证**
- ✅ **Flowable回调事件处理**
- ✅ **内部接口和前端接口分离**
- ✅ **多业务类型支持的扩展架构**

## 🏗️ 系统架构

### 核心组件层次

```
┌─────────────────────────────────────────────────────────────┐
│                    Controller Layer                         │
├─────────────────────────────────────────────────────────────┤
│  ProcessApprovalController  │  InternalProcessController    │
│     (前端接口)                │       (内部接口)              │
└─────────────────────────────────────────────────────────────┘
                              │
┌─────────────────────────────────────────────────────────────┐
│                    Service Layer                            │
├─────────────────────────────────────────────────────────────┤
│  IBProcessApprovalRecordService  │  IFlowableProcessService │
│  IDingTalkNotificationService   │  IFlowableCallbackHandler│
└─────────────────────────────────────────────────────────────┘
                              │
┌─────────────────────────────────────────────────────────────┐
│                    Data Layer                               │
├─────────────────────────────────────────────────────────────┤
│  BProcessApprovalRecord (业务流程主表)                       │
│  ProcessApprovalStatusEnum (Flowable7状态枚举)              │
└─────────────────────────────────────────────────────────────┘
                              │
┌─────────────────────────────────────────────────────────────┐
│                   External Integration                      │
├─────────────────────────────────────────────────────────────┤
│    Flowable7 Engine    │         DingTalk API               │
└─────────────────────────────────────────────────────────────┘
```

## 📊 数据模型

### 主要实体

#### 1. BProcessApprovalRecord (业务流程主表)

```java
public class BProcessApprovalRecord {
    private Long id;                              // 主键ID
    private ProcessBusTypeEnum busType;           // 业务类型
    private String refInfo;                       // 用户原始json（主表+子表数据）
    private String processInstanceId;             // Flowable流程实例ID
    private ProcessApprovalStatusEnum status;     // 审批状态（基于Flowable7）
    private Long refId;                          // 具体业务的主键id
    private Long createBy;                       // 创建人用户ID
    private LocalDateTime createAt;              // 记录创建时间
    private LocalDateTime updateAt;              // 记录最后更新时间
    private Long updateBy;                       // 最后更新人用户ID
}
```

#### 2. ProcessApprovalStatusEnum (Flowable7状态枚举)

```java
public enum ProcessApprovalStatusEnum {
    DRAFT(0, "草稿"),                    // 流程尚未启动
    STARTED(1, "已启动"),                // 流程实例已创建并启动
    IN_PROGRESS(2, "审批中"),            // 流程正在进行中
    SUSPENDED(3, "已暂停"),              // 流程已被暂停
    COMPLETED(4, "已完成"),              // 流程已正常结束
    REJECTED(5, "已拒绝"),               // 流程在某个节点被拒绝
    CANCELLED(6, "已撤销"),              // 流程被申请人或管理员撤销
    TERMINATED(7, "异常终止"),           // 流程因异常情况终止
    ROLLBACK(8, "已回退"),               // 流程被回退到之前节点
    WAITING_CONDITION(9, "等待条件"),     // 流程在条件网关等待
    WAITING_SIGNAL(10, "等待信号"),       // 流程在信号事件等待
    WAITING_MESSAGE(11, "等待消息"),      // 流程在消息事件等待
    WAITING_TIMER(12, "等待定时")         // 流程在定时器事件等待
}
```

## 🔧 核心服务接口

### 1. 审批记录服务 (IBProcessApprovalRecordService)

```java
public interface IBProcessApprovalRecordService {
    // 提交审批流程
    Long submitApproval(ProcessApprovalSubmitDTO submitDTO);
    
    // 处理审批操作（同意、拒绝、撤销等）
    Boolean processApproval(ProcessApprovalOperateDTO operateDTO);
    
    // 分页查询审批记录
    IPage<ProcessApprovalVO> queryApprovalPage(ProcessApprovalQueryDTO queryDTO);
    
    // 根据ID获取审批详情
    ProcessApprovalVO getApprovalDetail(Long id);
    
    // Flowable回调更新状态
    void updateStatusByProcessInstanceId(String processInstanceId, 
                                       ProcessApprovalStatusEnum status, Long operatorId);
    
    // 更多管理接口...
}
```

### 2. Flowable流程服务 (IFlowableProcessService)

```java
public interface IFlowableProcessService {
    // 启动流程实例
    String startProcess(Long businessKey, String processDefinitionJson, Map<String, Object> variables);
    
    // 处理任务
    boolean processTask(String processInstanceId, String taskId, String operationType, 
                       String comment, Map<String, Object> variables);
    
    // 流程管理操作
    void cancelProcess(String processInstanceId, String reason);
    void suspendProcess(String processInstanceId, String reason);
    void resumeProcess(String processInstanceId, String reason);
    
    // 流程信息查询
    List<ProcessApprovalVO.ApprovalHistoryVO> getProcessHistory(String processInstanceId);
    String getCurrentNodeName(String processInstanceId);
    Long getPendingTaskCount(Long userId);
    
    // 更多Flowable集成接口...
}
```

### 3. 钉钉通知服务 (IDingTalkNotificationService)

```java
public interface IDingTalkNotificationService {
    // 流程通知
    void sendProcessStartNotification(BProcessApprovalRecord approvalRecord, Map<String, Object> refInfo);
    void sendProcessOperateNotification(BProcessApprovalRecord approvalRecord, ProcessApprovalOperateDTO operateDTO);
    void sendProcessCompleteNotification(BProcessApprovalRecord approvalRecord, String finalResult);
    
    // 钉钉待办管理
    String createDingTalkTodoItem(Long approverUserId, BProcessApprovalRecord approvalRecord, Map<String, Object> taskInfo);
    void completeDingTalkTodoItem(String todoItemId, Long approverUserId, String operationResult);
    
    // 钉钉回调处理
    Map<String, Object> handleDingTalkCallback(String callbackType, Map<String, Object> callbackData);
    
    // 更多钉钉集成功能...
}
```

### 4. Flowable回调处理器 (IFlowableCallbackHandler)

```java
public interface IFlowableCallbackHandler {
    void onProcessStarted(String processInstanceId, String businessKey);
    void onTaskCreated(String processInstanceId, String taskId, String taskName, String assignee);
    void onTaskCompleted(String processInstanceId, String taskId, String taskName, String assignee, String outcome);
    void onProcessCompleted(String processInstanceId, String businessKey, String endState);
    void onProcessCancelled(String processInstanceId, String businessKey, String reason);
    // 更多回调事件...
}
```

## 🌐 API接口设计

### 前端接口 (`/api/process/approval`)

```bash
# 审批流程管理
POST   /api/process/approval/submit          # 提交审批流程
POST   /api/process/approval/operate         # 处理审批操作
POST   /api/process/approval/query/page      # 分页查询审批记录
GET    /api/process/approval/detail/{id}     # 获取审批详情

# 流程控制
POST   /api/process/approval/cancel/{id}     # 撤销审批流程
POST   /api/process/approval/suspend/{id}    # 暂停审批流程
POST   /api/process/approval/resume/{id}     # 恢复审批流程

# 用户相关
GET    /api/process/approval/my/pending/count           # 我的待办数量
GET    /api/process/approval/my/application/statistics  # 我的申请统计
GET    /api/process/approval/my/tasks                   # 我的待办任务

# 工具接口
POST   /api/process/approval/validate/definition        # 验证流程定义
GET    /api/process/approval/image/{processInstanceId}  # 获取流程图片
```

### 内部接口 (`/internal/process`)

```bash
# 内部服务调用
POST   /internal/process/submit                        # 内部提交审批
GET    /internal/process/record/by-business           # 根据业务查询记录
GET    /internal/process/record/by-instance/{id}      # 根据流程实例查询
POST   /internal/process/status/update                # 内部更新状态
POST   /internal/process/status/batch                 # 批量查询状态

# 回调接口
POST   /internal/process/callback/flowable            # Flowable引擎回调
POST   /internal/process/callback/dingtalk            # 钉钉回调

# 服务管理
GET    /internal/process/health                       # 健康检查
GET    /internal/process/info                         # 服务信息
POST   /internal/process/validate/config              # 验证配置
```

## 📝 核心业务流程

### 1. 审批提交流程

```mermaid
sequenceDiagram
    participant Frontend
    participant Controller
    participant ApprovalService
    participant FlowableService
    participant DingTalkService
    participant Database

    Frontend->>Controller: 提交审批请求
    Controller->>ApprovalService: submitApproval()
    ApprovalService->>ApprovalService: validateProcessDefinitionMatch()
    ApprovalService->>ApprovalService: buildRefInfo()
    ApprovalService->>Database: 保存审批记录(DRAFT/STARTED)
    
    alt 非草稿模式
        ApprovalService->>FlowableService: startProcess()
        FlowableService-->>ApprovalService: 返回流程实例ID
        ApprovalService->>Database: 更新流程实例ID(IN_PROGRESS)
        ApprovalService->>DingTalkService: 发送启动通知
    end
    
    ApprovalService-->>Controller: 返回审批记录ID
    Controller-->>Frontend: 返回成功结果
```

### 2. Flowable回调处理流程

```mermaid
sequenceDiagram
    participant Flowable
    participant CallbackHandler
    participant ApprovalService
    participant DingTalkService
    participant Database

    Flowable->>CallbackHandler: 流程事件回调
    CallbackHandler->>ApprovalService: updateStatusByProcessInstanceId()
    ApprovalService->>Database: 更新审批状态
    CallbackHandler->>DingTalkService: 发送相关通知
    
    alt 任务创建事件
        CallbackHandler->>DingTalkService: 创建钉钉待办
        CallbackHandler->>DingTalkService: 发送任务通知
    end
    
    alt 流程完成事件  
        CallbackHandler->>DingTalkService: 发送完成通知
        CallbackHandler->>DingTalkService: 清理钉钉待办
    end
```

## 🎨 关键设计特性

### 1. **refInfo设计** 📦
`refInfo` 字段存储完整的业务数据JSON，包括：
- **主表数据**: 表单主要字段的键值对
- **子表数据**: 多个子表的数据列表映射  
- **流程定义**: 用于流程启动的完整JSON定义
- **扩展参数**: 申请理由、紧急程度等附加信息

**前端回显优势**:
- 一次查询获取所有显示所需数据
- 支持复杂的主子表结构回显
- 便于历史数据的完整查看

### 2. **流程定义匹配验证** 🔍
```java
// 核心验证逻辑
private void validateProcessDefinitionMatch(ProcessApprovalSubmitDTO submitDTO) {
    // 1. 解析钉钉流程定义JSON
    // 2. 提取需要的字段定义  
    // 3. 验证提交的主表和子表数据是否包含所需字段
    // 4. 验证字段类型和格式是否匹配
}
```

### 3. **状态驱动的业务逻辑** 🔄
基于Flowable7的完整状态集合，提供：
- **状态判断方法**: `isInProgress()`, `isFinalStatus()`, `canCancel()` 等
- **状态变更跟踪**: 完整的状态变迁记录
- **业务规则控制**: 基于状态的权限和操作控制

### 4. **钉钉集成架构** 📱
- **卡片消息**: 结构化的审批信息展示
- **待办事项**: 与钉钉待办系统深度集成
- **回调处理**: 处理用户在钉钉中的操作反馈
- **批量通知**: 支持高效的批量消息发送

### 5. **多业务类型支持** 🔧
通过 `ProcessBusTypeEnum` 支持:
- **LOW_CODE_BUSINESS**: 低代码表单业务
- **扩展预留**: 为后续其他业务类型预留接口

## 📋 部署和配置

### Maven 依赖
```xml
<dependencies>
    <!-- Flowable -->
    <dependency>
        <groupId>org.flowable</groupId>
        <artifactId>flowable-spring-boot-starter</artifactId>
        <version>7.x.x</version>
    </dependency>
    
    <!-- 钉钉SDK -->
    <dependency>
        <groupId>com.aliyun</groupId>
        <artifactId>dingtalk</artifactId>
        <version>latest</version>
    </dependency>
    
    <!-- 其他依赖 -->
</dependencies>
```

### 配置示例
```yaml
# application.yml
flowable:
  database-schema-update: true
  async-executor-activate: true
  
dingtalk:
  app-key: ${DINGTALK_APP_KEY}
  app-secret: ${DINGTALK_APP_SECRET}
  
space-fusion:
  process:
    callback-base-url: ${CALLBACK_BASE_URL}
    notification-enabled: true
```

## 🚀 使用示例

### 提交低代码表单审批
```java
ProcessApprovalSubmitDTO submitDTO = new ProcessApprovalSubmitDTO()
    .setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS)
    .setRefId(formId)
    .setProcessDefinitionJson(processDefinitionJson)
    .setMainTableData(mainData)
    .setSubTableData(subDataMap)
    .setReason("请审批我的申请")
    .setUrgencyLevel(2);

Long approvalRecordId = approvalRecordService.submitApproval(submitDTO);
```

### 处理审批操作
```java
ProcessApprovalOperateDTO operateDTO = new ProcessApprovalOperateDTO()
    .setApprovalRecordId(recordId)
    .setProcessInstanceId(processInstanceId)
    .setTaskId(taskId)
    .setOperationType("APPROVE")
    .setComment("同意此申请");

Boolean success = approvalRecordService.processApproval(operateDTO);
```

### 钉钉回调处理
```java
@PostMapping("/callback/dingtalk")
public Map<String, Object> handleDingTalkCallback(@RequestBody Map<String, Object> callbackData) {
    return dingTalkNotificationService.handleDingTalkCallback(
        callbackData.get("callbackType").toString(), 
        callbackData
    );
}
```

## 🔮 后续扩展规划

1. **多业务类型支持**: 扩展更多 `ProcessBusTypeEnum` 值
2. **自定义审批节点**: 支持更复杂的审批流程定义
3. **消息队列集成**: 异步处理大量通知消息
4. **流程分析报表**: 提供审批效率和状态统计
5. **移动端H5**: 支持移动端审批操作

---

**开发者**: system  
**版本**: 1.0.0  
**最后更新**: 2025-01-01  
**状态**: ✅ 开发完成，待具体实现细节填充 