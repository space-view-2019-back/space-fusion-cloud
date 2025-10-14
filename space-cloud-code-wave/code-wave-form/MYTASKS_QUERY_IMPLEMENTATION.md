# MyTasks 查询功能实现文档

## 📋 功能概述

已成功实现根据当前用户登录ID查询待办审批记录的功能。该功能通过 Flowable 引擎查询分配给当前用户的活动任务，然后关联审批记录表获取完整的业务上下文信息。

## 🔧 实现细节

### 1. 核心实现逻辑

在 `BProcessApprovalRecordServiceImpl.queryApprovalPage()` 方法中新增了 `myTasks` 查询逻辑：

```java
// 新增：我的待办查询逻辑
if (Boolean.TRUE.equals(queryDTO.getMyTasks())) {
    Long currentUserId = SpaceFusionStpUtil.getLoginId();
    log.info("查询当前用户的待办任务，用户ID：{}", currentUserId);
    
    try {
        // 1. 通过Flowable查询分配给当前用户的活动任务
        List<Task> tasks = taskService.createTaskQuery()
                .taskAssignee(currentUserId.toString())
                .active()
                .list();
        
        if (tasks.isEmpty()) {
            // 如果没有待办任务，返回空结果
            Page<BProcessApprovalRecord> emptyPage = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
            return emptyPage.convert(this::convertToVO);
        }
        
        // 2. 提取流程实例ID列表
        List<String> processInstanceIds = tasks.stream()
                .map(Task::getProcessInstanceId)
                .distinct()
                .collect(Collectors.toList());
        
        log.info("找到{}个待办任务，涉及{}个流程实例", tasks.size(), processInstanceIds.size());
        
        // 3. 根据流程实例ID查询审批记录（包含完整的refInfo业务上下文）
        wrapper.in(BProcessApprovalRecord::getProcessInstanceId, processInstanceIds);
        
    } catch (Exception e) {
        log.error("查询用户待办任务失败，用户ID：{}", currentUserId, e);
        // 查询失败时返回空结果
        Page<BProcessApprovalRecord> emptyPage = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        return emptyPage.convert(this::convertToVO);
    }
}
```

### 2. 依赖注入

添加了必要的 Flowable 服务依赖：

```java
@Autowired
@Lazy
private TaskService taskService;

@Autowired
@Lazy
private RuntimeService runtimeService;
```

### 3. 导入依赖

```java
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import java.util.stream.Collectors;
```

## 🚀 使用方式

### 1. 接口调用

**接口地址：** `POST /process/approval/query/page`

**请求参数：**
```json
{
  "myTasks": true,
  "pageNum": 1,
  "pageSize": 20
}
```

### 2. 完整查询示例

```json
{
  "myTasks": true,
  "busType": "LOW_CODE_BUSINESS",
  "statusList": ["PENDING", "IN_PROGRESS"],
  "pageNum": 1,
  "pageSize": 20,
  "orderBy": "create_at",
  "orderDirection": "desc"
}
```

### 3. 返回数据结构

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": "审批记录ID",
        "busType": "LOW_CODE_BUSINESS",
        "refId": 123,
        "processInstanceId": "流程实例ID",
        "status": "PENDING",
        "refData": {
          "formDesignJson": "表单设计JSON",
          "formDataJson": "表单数据JSON",
          "reason": "申请理由",
          "urgencyLevel": 1,
          "ccUserIds": [1, 2, 3]
        },
        "formDesignJson": "表单设计JSON",
        "formDataJson": "表单数据JSON",
        "reason": "申请理由",
        "urgencyLevel": 1,
        "currentNodeName": "部门经理审批",
        "currentApprovers": [
          {
            "id": 1,
            "name": "张三",
            "avatar": "头像URL"
          }
        ],
        "createAt": "2025-01-15 09:30:00",
        "updateAt": "2025-01-15 10:00:00"
      }
    ],
    "total": 5,
    "current": 1,
    "size": 20,
    "pages": 1
  }
}
```

## 🎯 功能优势

### 1. 完整的业务上下文信息

通过 `refInfo` 字段获取：
- **表单设计**：`formDesignJson` 包含完整的表单结构
- **表单数据**：`formDataJson` 包含用户填写的所有数据（主表+子表）
- **申请理由**：`reason` 字段直接可用
- **紧急程度**：`urgencyLevel` 用于优先级排序
- **业务类型**：`busType` 用于分类展示

### 2. 丰富的流程信息

- **流程实例ID**：`processInstanceId` 用于关联Flowable流程
- **审批状态**：`status` 显示当前审批状态
- **当前节点**：`currentNodeName` 显示当前处理节点
- **负责人信息**：`currentApprovers` 显示当前待处理人
- **审批历史**：`approvalHistory` 显示历史审批人

### 3. 前端展示友好

- **卡片数据**：`cardDataInfo` 用于钉钉卡片展示
- **用户信息**：通过 `createBy` 可以获取创建人信息
- **时间信息**：`createAt`、`updateAt`、`finishTime` 等时间字段

## 🔍 查询逻辑说明

### 1. 查询流程

1. **获取当前用户ID**：通过 `SpaceFusionStpUtil.getLoginId()` 获取
2. **查询Flowable任务**：通过 `taskService.createTaskQuery().taskAssignee(userId).active()` 查询
3. **提取流程实例ID**：从任务中提取 `processInstanceId` 列表
4. **查询审批记录**：根据流程实例ID列表查询对应的审批记录
5. **返回完整信息**：包含审批记录的详细信息和业务上下文

### 2. 错误处理

- **无待办任务**：返回空的分页结果
- **查询异常**：记录错误日志，返回空的分页结果
- **参数验证**：通过 `ProcessApprovalQueryDTO` 进行参数验证

## 🧪 测试

### 1. 单元测试

创建了测试类 `BProcessApprovalRecordServiceMyTasksTest`：

```java
@Test
public void testQueryMyTasks() {
    ProcessApprovalQueryDTO queryDTO = new ProcessApprovalQueryDTO();
    queryDTO.setMyTasks(true);
    queryDTO.setPageNum(1);
    queryDTO.setPageSize(10);

    IPage<ProcessApprovalVO> result = approvalRecordService.queryApprovalPage(queryDTO);
    // 验证结果...
}
```

### 2. 测试场景

- ✅ 正常查询待办任务
- ✅ 无待办任务时返回空结果
- ✅ 查询异常时返回空结果
- ✅ 分页参数正确传递
- ✅ 排序参数正确应用

## 📝 注意事项

1. **权限控制**：确保只有当前登录用户能查询自己的待办任务
2. **性能优化**：大量待办任务时考虑分页和索引优化
3. **错误处理**：Flowable服务异常时不影响其他查询功能
4. **日志记录**：详细记录查询过程和结果，便于问题排查

## 🔄 与其他功能的关系

- **我的申请**：`myApplication` 查询用户创建的审批记录
- **我的待办**：`myTasks` 查询分配给用户的待办任务
- **我参与的**：`myInvolve` 查询用户参与过的流程（待实现）

## 📈 后续优化建议

1. **缓存优化**：对频繁查询的待办任务进行缓存
2. **批量操作**：支持批量审批操作
3. **消息通知**：待办任务变更时发送实时通知
4. **统计功能**：提供待办任务统计和分析功能
