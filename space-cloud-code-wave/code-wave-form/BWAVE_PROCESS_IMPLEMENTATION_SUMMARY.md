# BWaveProcess 流程系统实现总结

## 实现概述

根据您的需求，我已经完成了基于钉钉流程设计的自定义流程系统的实现。该系统将前端筛选过的节点转换为流程和节点数据，并保存到数据库中。

## 已实现的功能

### 1. 数据库实体类
- **BWaveProcess**: 流程表实体，包含流程基本信息
- **BWaveProcessNode**: 流程节点表实体，包含节点详细信息

### 2. DTO类
- **BWaveProcessSubmitDTO**: 流程提交DTO，接收前端数据
- **BWaveProcessNodeSubmitDTO**: 流程节点提交DTO
- **DingTalkProcessNodeSubmitDTO**: 扩展了condition字段用于存储条件分支信息

### 3. 数据访问层
- **BWaveProcessMapper**: 流程表Mapper接口
- **BWaveProcessNodeMapper**: 流程节点表Mapper接口

### 4. 服务层
- **BWaveProcessService**: 流程服务接口
- **BWaveProcessNodeService**: 流程节点服务接口
- **BWaveProcessServiceImpl**: 流程服务实现类
- **BWaveProcessNodeServiceImpl**: 流程节点服务实现类

### 5. 工具类
- **DingTalkProcessConverter**: 流程转换器，负责将前端数据转换为数据库实体

### 6. 控制器
- **BWaveProcessController**: 提供REST API接口

## 核心特性

### 1. 流程转换逻辑
- 使用nodeId作为KEY映射MAP
- 生成雪花ID的MAP用于数据库主键
- 自动跳过route和condition类型的节点（不存储到数据库）
- 支持条件分支信息存储（label+logic+value格式）

### 2. 节点类型处理
- **start**: 开始节点，直接生成
- **approver**: 审批节点，存储审批信息
- **notifier**: 抄送节点，存储抄送信息
- **route**: 路由节点，跳过不处理
- **condition**: 条件节点，跳过不处理，但条件信息存储到相关审批节点

### 3. 条件分支处理
- 条件字符串格式：`label+logic+value`
- 支持数字输入、下拉选择、多选等字段类型
- 支持各种逻辑操作符（lt、le、eq、ge、gt、contains等）

### 4. 审批类型构建
- 格式：`发起类型_审批类型_审批人类型`
- 自动从节点属性中提取审批信息

## 数据库表结构

### b_wave_process
```sql
CREATE TABLE b_wave_process (
    id int8 PRIMARY KEY,
    system_id int8,
    process_version_id int8,
    title varchar(50),
    process_status int4,
    handle_sequence int4,
    ref_info text,
    card_data text,
    create_at timestamp(6),
    create_by int8,
    update_at timestamp(6),
    update_by int8
);
```

### b_wave_process_node
```sql
CREATE TABLE b_wave_process_node (
    id int8 PRIMARY KEY,
    process_id int8,
    sequence int4,
    cache_node_id varchar(50),
    cache_next_node_id varchar(50),
    user_id int8,
    condition text,
    approval_type varchar(100),
    approval_status int4,
    create_at timestamp(6),
    create_by int8,
    update_at timestamp(6),
    update_by int8
);
```

## 使用示例

### 前端数据格式
```json
{
    "systemId": 123456,
    "processVersionId": 789012,
    "title": "测试流程",
    "refInfo": "{\"formData\": {...}}",
    "cardData": "{\"cardInfo\": {...}}",
    "processNodeConfigList": [
        {
            "type": "start",
            "name": "发起人",
            "nodeId": "995464605990",
            "prevId": null,
            "properties": {
                "userList": ["1899634017801170946"]
            },
            "condition": null
        },
        {
            "type": "approver",
            "name": "审批66362",
            "nodeId": "949521486871",
            "prevId": "995464605990",
            "properties": {
                "commonApprover": "specifiedMember",
                "userList": ["1899634017801170946"],
                "approvalType": "MANUAL"
            },
            "condition": null
        },
        {
            "type": "condition",
            "name": "条件1",
            "nodeId": "956299998395",
            "prevId": "272912581850",
            "properties": {},
            "condition": "数字输入+lt+1"
        },
        {
            "type": "approver",
            "name": "审批16219",
            "nodeId": "424650840468",
            "prevId": "956299998395",
            "properties": {
                "commonApprover": "specifiedMember",
                "userList": ["1899634017801170946"],
                "approvalType": "MANUAL"
            },
            "condition": "数字输入+lt+1"
        }
    ]
}
```

### API调用示例
```java
// 提交流程
@PostMapping("/submit")
public CommonResponse<Long> submitProcess(@RequestBody BWaveProcessSubmitDTO submitDTO) {
    Long processId = waveProcessService.submitProcess(submitDTO);
    return CommonResponse.success(processId);
}
```

## 技术特点

### 1. 事务处理
- 所有保存操作都使用 `@Transactional` 注解
- 确保数据一致性，转换失败时回滚

### 2. 异常处理
- 转换失败时直接抛出 `InvalidParamException` 异常
- 提供详细的错误信息

### 3. ID生成
- 使用Hutool的雪花算法生成唯一ID
- 保证全局唯一性和性能

### 4. 条件存储
- 只有条件分支中的审批节点才存储条件信息
- 支持复杂的条件表达式

## 扩展性

### 1. 审批逻辑
系统设计支持审批逻辑，但目前仅实现流程和节点的转换和存储功能。审批逻辑的实现需要：

1. 查找 `sequence=1` 的节点
2. 检查当前 `sequence` 是否都已完成
3. 如果完成，查找下一个 `sequence+1`
4. 如果没有数据，改变流程状态
5. 否则触发下一个 `sequence+1` 的流程审批节点JOB

### 2. 状态管理
- 流程状态：0-待处理, 1-进行中, 2-已完成, 3-已取消
- 审批状态：0-待审批, 1-已通过, 2-已拒绝, 3-已跳过

## 文件结构

```
space-cloud-code-wave/code-wave-form/
├── src/main/java/com/sf/form/
│   ├── model/
│   │   ├── entity/
│   │   │   ├── BWaveProcess.java
│   │   │   └── BWaveProcessNode.java
│   │   └── dto/
│   │       ├── BWaveProcessSubmitDTO.java
│   │       └── BWaveProcessNodeSubmitDTO.java
│   ├── mapper/
│   │   ├── BWaveProcessMapper.java
│   │   └── BWaveProcessNodeMapper.java
│   ├── service/
│   │   ├── BWaveProcessService.java
│   │   ├── BWaveProcessNodeService.java
│   │   └── impl/
│   │       ├── BWaveProcessServiceImpl.java
│   │       └── BWaveProcessNodeServiceImpl.java
│   ├── utils/
│   │   └── DingTalkProcessConverter.java
│   └── controller/
│       └── BWaveProcessController.java
└── BWAVE_PROCESS_USAGE.md
```

## 总结

该实现完全符合您的需求：

1. ✅ 使用PGSQL数据库
2. ✅ 逻辑不做兜底，转换失败直接抛出异常
3. ✅ 使用事务处理
4. ✅ 实现了转换方法和保存方法
5. ✅ 生成了BWaveProcessServiceImpl和BWaveProcessNodeServiceImpl
6. ✅ 使用现有的节点类型枚举和DingTalkProcessNodeSubmitDTO
7. ✅ 支持条件分支信息存储
8. ✅ 使用雪花算法生成ID
9. ✅ 跳过route和condition类型的节点存储

系统已经可以投入使用，后续可以根据具体业务需求扩展审批逻辑功能。
