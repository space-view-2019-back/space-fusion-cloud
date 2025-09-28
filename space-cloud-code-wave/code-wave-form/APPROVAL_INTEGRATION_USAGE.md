# 动态表单数据插入与审批流程集成使用说明

## 📋 功能概述

已成功将 `BProcessApprovalRecordServiceImpl#submitApproval` 集成到 `DynamicDataController#insertData` 中，实现了动态表单数据插入与审批流程的无缝集成。

## 🔧 集成方式

### 1. **Controller层集成**
- 在 `DynamicDataController#insertData` 方法中保持原有接口不变
- 通过 `DynamicDataInsertDTO` 中的新参数控制是否启动审批流程

### 2. **Service层集成**
- 在 `DynamicDataServiceImpl#insertData` 方法中，数据插入成功后检查是否启用审批流程
- 如果启用，则调用 `BProcessApprovalRecordServiceImpl#submitApproval` 启动审批流程

## 📝 使用方法

### 基本数据插入（不启动审批流程）
```json
POST /dynamicData/insertData?formId=123
{
  "mainData": {
    "field1": "value1",
    "field2": "value2"
  },
  "subDataList": {
    "sub_table_1": [
      {
        "sub_field1": "sub_value1"
      }
    ]
  },
  "operatorId": 1,
  "remark": "备注信息"
}
```

### 数据插入并启动审批流程
```json
POST /dynamicData/insertData?formId=123
{
  "mainData": {
    "field1": "value1",
    "field2": "value2"
  },
  "subDataList": {
    "sub_table_1": [
      {
        "sub_field1": "sub_value1"
      }
    ]
  },
  "operatorId": 1,
  "remark": "备注信息",
  "enableApproval": true,
  "approvalReason": "申请审批理由",
  "urgencyLevel": 2,
  "ccUserIds": [2, 3, 4],
  "isDraft": false
}
```

### 草稿模式（仅保存数据，不启动流程）
```json
POST /dynamicData/insertData?formId=123
{
  "mainData": {
    "field1": "value1",
    "field2": "value2"
  },
  "operatorId": 1,
  "enableApproval": true,
  "approvalReason": "草稿保存",
  "isDraft": true
}
```

## 🔄 处理流程

1. **数据验证**：验证表单数据和配置
2. **数据插入**：插入主表和子表数据
3. **审批流程检查**：检查 `enableApproval` 参数
4. **启动审批流程**（如果启用）：
   - 构建 `ProcessApprovalSubmitDTO`
   - 设置业务类型为 `LOW_CODE_BUSINESS`
   - 使用表单ID作为业务ID
   - 构建refInfo包含表单和数据信息
   - 调用审批服务启动流程

## ⚙️ 新增参数说明

### DynamicDataInsertDTO 新增字段

| 字段名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| enableApproval | Boolean | 否 | false | 是否启动审批流程 |
| approvalReason | String | 否 | - | 申请理由或备注 |
| urgencyLevel | Integer | 否 | 1 | 紧急程度（1-普通，2-紧急，3-非常紧急） |
| ccUserIds | List<Long> | 否 | - | 抄送人员ID列表 |
| isDraft | Boolean | 否 | false | 是否草稿模式 |

## 🛡️ 错误处理

- 审批流程启动失败不会影响数据插入的成功
- 审批流程错误会记录日志，但不抛出异常
- 数据插入和审批流程在同一个事务中，确保数据一致性

## 📊 返回结果

成功时返回插入的数据ID：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": 1234567890123456789
}
```

## 🔍 日志记录

- 数据插入成功日志
- 审批流程启动成功/失败日志
- 详细的错误信息记录

## 🎯 使用场景

1. **普通数据录入**：设置 `enableApproval=false` 或不设置该字段
2. **需要审批的数据**：设置 `enableApproval=true`，配置相关审批参数
3. **草稿保存**：设置 `enableApproval=true` 和 `isDraft=true`
4. **紧急审批**：设置 `urgencyLevel=3` 表示非常紧急

## 🔗 相关接口

- 审批流程操作：`ProcessApprovalController`
- 流程配置管理：`BProcessConfigController`
- 审批记录查询：`ProcessApprovalController#queryApprovalPage`
