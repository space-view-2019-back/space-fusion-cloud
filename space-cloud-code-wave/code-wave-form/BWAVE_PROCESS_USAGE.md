# BWaveProcess 流程系统使用说明

## 概述

BWaveProcess 是一个基于钉钉流程设计的自定义流程系统，用于将前端筛选过的节点转换为流程和节点数据并保存到数据库中。

## 核心功能

### 1. 流程转换
- 将前端提交的钉钉流程节点配置转换为数据库实体
- 支持 start、approver、notifier 等节点类型
- 自动跳过 route 和 condition 类型的节点（不存储到数据库）
- 使用雪花算法生成唯一ID

### 2. 节点管理
- 支持条件分支信息存储（label+logic+value）
- 自动构建审批类型字符串
- 支持用户ID提取和存储

## 数据库表结构

### b_wave_process（流程表）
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

### b_wave_process_node（流程节点表）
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

### 1. 提交流程

```java
@RestController
public class ProcessController {
    
    @Autowired
    private BWaveProcessService waveProcessService;
    
    @PostMapping("/submit")
    public CommonResponse<Long> submitProcess(@RequestBody BWaveProcessSubmitDTO submitDTO) {
        Long processId = waveProcessService.submitProcess(submitDTO);
        return CommonResponse.success(processId);
    }
}
```

### 2. 前端数据格式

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
        },
        {
            "type": "notifier",
            "name": "抄送43105",
            "nodeId": "868011873889",
            "prevId": "272912581850",
            "properties": {
                "userList": ["1555462090354814979"]
            },
            "condition": null
        }
    ]
}
```

## 节点类型说明

### 支持的节点类型
- **start**: 开始节点
- **approver**: 审批节点
- **notifier**: 抄送节点

### 跳过的节点类型
- **route**: 路由节点（不存储到数据库）
- **condition**: 条件节点（不存储到数据库，但条件信息会存储到相关审批节点中）

## 条件分支处理

### 条件格式
条件字符串格式：`label+logic+value`

### 示例
- `数字输入+lt+1` - 数字输入字段小于1
- `下拉选择+eq+选项1` - 下拉选择字段等于"选项1"
- `多选+contains+选项A` - 多选字段包含"选项A"

## 审批类型构建

审批类型字符串格式：`发起类型_审批类型_审批人类型`

### 示例
- `START` - 开始节点
- `APPROVER_MANUAL_SPECIFIED_MEMBER` - 手动审批，指定成员
- `NOTIFIER` - 抄送节点

## 流程状态

### 流程状态码
- `0` - 待处理
- `1` - 进行中
- `2` - 已完成
- `3` - 已取消

### 审批状态码
- `0` - 待审批
- `1` - 已通过
- `2` - 已拒绝
- `3` - 已跳过

## 注意事项

1. **事务处理**: 所有保存操作都使用 `@Transactional` 注解确保数据一致性
2. **异常处理**: 转换失败时直接抛出 `InvalidParamException` 异常
3. **ID生成**: 使用 Hutool 的雪花算法生成唯一ID
4. **条件存储**: 只有条件分支中的审批节点才会存储条件信息
5. **节点序号**: 自动按顺序分配节点序号，跳过 route 和 condition 节点

## API 接口

### 提交流程
```
POST /api/wave-process/submit
Content-Type: application/json

{
    "systemId": 123456,
    "processVersionId": 789012,
    "title": "测试流程",
    "refInfo": "{\"formData\": {...}}",
    "cardData": "{\"cardInfo\": {...}}",
    "processNodeConfigList": [...]
}
```

### 获取流程信息
```
GET /api/wave-process/{processId}
```

### 更新流程状态
```
PUT /api/wave-process/{processId}/status?status=1&handleSequence=2
```

## 扩展功能

### 审批逻辑
系统设计支持审批逻辑，但目前仅实现流程和节点的转换和存储功能。审批逻辑的实现需要：

1. 查找 `sequence=1` 的节点
2. 检查当前 `sequence` 是否都已完成
3. 如果完成，查找下一个 `sequence+1`
4. 如果没有数据，改变流程状态
5. 否则触发下一个 `sequence+1` 的流程审批节点JOB

这部分功能可以根据具体业务需求进行扩展实现。
