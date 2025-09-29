# 钉钉流程节点集成使用指南

## 📋 概述

本文档介绍如何在动态表单中集成钉钉流程节点配置，实现灵活的审批流程管理。通过钉钉流程节点配置，可以动态指定审批人、设置条件分支、配置通知等。

## 🏗️ 架构设计

### 核心组件

1. **DingTalkProcessNodeParameterExtractor** - 钉钉流程节点参数解析器
2. **ProcessApprovalSubmitDTO** - 审批提交DTO（支持钉钉配置）
3. **DynamicDataInsertDTO** - 动态数据插入DTO（支持钉钉配置）
4. **BProcessApprovalRecordServiceImpl** - 审批记录服务（集成参数解析）

### 数据流程

```
前端钉钉配置 → DingTalkProcessNodeDTO → 参数解析器 → 流程变量 → Flowable引擎
```

## 🚀 使用方法

### 1. 前端配置钉钉流程节点

前端需要按照钉钉流程节点格式配置审批流程：

```javascript
// 钉钉流程节点配置示例
const processNodeConfig = {
  type: "APPROVER",  // 节点类型：START, APPROVER, ROUTE, CONDITION, NOTIFIER
  name: "部门审批",
  nodeId: "node1",
  properties: {
    approvalType: "user",  // 审批类型：user, role, department, common
    actType: "AND",        // 审批方式：AND, OR
    approvers: [
      {
        approverType: "user",
        userIds: ["user456", "user789"]
      }
    ]
  },
  childNode: {
    type: "ROUTE",
    name: "条件分支",
    nodeId: "route1",
    conditionNodes: [
      {
        name: "金额大于1000",
        nodeId: "condition1",
        properties: {
          conditions: [
            {
              paramKey: "amount",
              paramLabel: "金额",
              key: "gt",
              upperBound: "1000"
            }
          ]
        }
      }
    ]
  }
};
```

### 2. 提交表单数据时传递钉钉配置

```javascript
// 提交表单数据
const submitData = {
  mainData: {
    amount: 1500,
    reason: "采购申请",
    department: "技术部"
  },
  subDataList: {
    "purchase_items": [
      {
        itemName: "笔记本电脑",
        quantity: 2,
        unitPrice: 5000
      }
    ]
  },
  // 审批流程配置
  enableApproval: true,
  approvalReason: "采购申请需要审批",
  urgencyLevel: 2,
  ccUserIds: [1001, 1002],
  isDraft: false,
  // 钉钉流程节点配置
  processNodeConfig: processNodeConfig
};

// 调用API
fetch('/api/dynamicData/insertData?formId=123', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify(submitData)
});
```

### 3. 后端处理流程

后端会自动解析钉钉配置并转换为流程变量：

```java
// 在 BProcessApprovalRecordServiceImpl 中
Map<String, Object> variables = buildProcessVariables(submitDTO, processConfig);

// 如果提供了钉钉配置，会提取以下变量：
// - processName: 流程名称
// - processType: 流程类型
// - approvers: 审批人配置
// - conditions: 条件配置
// - notifiers: 通知人配置
// - 表单数据变量
```

## 📊 支持的节点类型

### 1. 审批节点 (APPROVER)

```json
{
  "type": "APPROVER",
  "name": "部门审批",
  "properties": {
    "approvalType": "user",
    "actType": "AND",
    "approvers": [
      {
        "approverType": "user",
        "userIds": ["user456", "user789"]
      },
      {
        "approverType": "role",
        "roleIds": ["role123"]
      },
      {
        "approverType": "department",
        "departmentIds": ["dept456"],
        "departmentApprovalType": "LEADER"
      }
    ]
  }
}
```

### 2. 路由节点 (ROUTE)

```json
{
  "type": "ROUTE",
  "name": "条件分支",
  "conditionNodes": [
    {
      "name": "金额大于1000",
      "properties": {
        "conditions": [
          {
            "paramKey": "amount",
            "paramLabel": "金额",
            "key": "gt",
            "upperBound": "1000"
          }
        ]
      }
    }
  ]
}
```

### 3. 通知节点 (NOTIFIER)

```json
{
  "type": "NOTIFIER",
  "name": "结果通知",
  "properties": {
    "notifiers": [
      {
        "notifierType": "user",
        "userIds": ["user999"]
      },
      {
        "notifierType": "department",
        "departmentIds": ["dept123"]
      }
    ]
  }
}
```

## 🔧 参数解析器功能

### 1. 基础变量提取

- `processName`: 流程名称
- `processType`: 流程类型
- `initiator`: 发起人ID
- `initiatorName`: 发起人姓名

### 2. 审批人配置提取

- `approvalType`: 审批类型
- `actType`: 审批方式
- `approvers`: 审批人列表
- `multiApprovalType`: 多人审批处理方式

### 3. 条件配置提取

- `conditions`: 条件列表
- 每个条件包含名称和表达式

### 4. 通知配置提取

- `notifiers`: 通知人列表
- 支持用户、角色、部门等通知方式

### 5. 表单数据变量

- 自动提取表单数据作为流程变量
- 复杂对象转换为JSON字符串
- 过滤系统字段

## 📝 使用示例

### 示例1：简单审批流程

```javascript
const simpleApproval = {
  type: "APPROVER",
  name: "部门经理审批",
  properties: {
    approvalType: "user",
    approvers: [
      {
        approverType: "user",
        userIds: ["manager123"]
      }
    ]
  }
};
```

### 示例2：条件分支流程

```javascript
const conditionalApproval = {
  type: "ROUTE",
  name: "金额审批",
  conditionNodes: [
    {
      name: "小额审批",
      properties: {
        conditions: [
          {
            paramKey: "amount",
            key: "le",
            upperBoundEqual: "1000"
          }
        ]
      },
      childNode: {
        type: "APPROVER",
        name: "直接主管审批",
        properties: {
          approvers: [
            {
              approverType: "user",
              userIds: ["supervisor123"]
            }
          ]
        }
      }
    },
    {
      name: "大额审批",
      properties: {
        conditions: [
          {
            paramKey: "amount",
            key: "gt",
            lowerBound: "1000"
          }
        ]
      },
      childNode: {
        type: "APPROVER",
        name: "部门经理审批",
        properties: {
          approvers: [
            {
              approverType: "user",
              userIds: ["manager123"]
            }
          ]
        }
      }
    }
  ]
};
```

### 示例3：多级审批流程

```javascript
const multiLevelApproval = {
  type: "APPROVER",
  name: "直接主管审批",
  properties: {
    approvalType: "user",
    approvers: [
      {
        approverType: "user",
        userIds: ["supervisor123"]
      }
    ]
  },
  childNode: {
    type: "APPROVER",
    name: "部门经理审批",
    properties: {
      approvalType: "user",
      approvers: [
        {
          approverType: "user",
          userIds: ["manager123"]
        }
      ]
    },
    childNode: {
      type: "NOTIFIER",
      name: "结果通知",
      properties: {
        notifiers: [
          {
            notifierType: "user",
            userIds: ["applicant123"]
          }
        ]
      }
    }
  }
};
```

## 🧪 测试

运行单元测试验证功能：

```bash
mvn test -Dtest=DingTalkProcessNodeParameterExtractorTest
```

测试覆盖：
- 审批人节点参数提取
- 路由节点条件提取
- 通知节点配置提取
- 复杂流程节点处理
- 空值处理

## 🔍 调试和日志

系统会记录详细的调试日志：

```
INFO  - 使用钉钉流程节点配置提取参数
DEBUG - 提取的流程变量: {processName=部门审批, processType=APPROVER, ...}
INFO  - 钉钉流程节点配置提取到5个流程变量
```

## ⚠️ 注意事项

1. **节点ID唯一性**: 确保所有节点的nodeId在流程中唯一
2. **条件表达式**: 条件表达式会被转换为Flowable可执行的格式
3. **用户ID格式**: 审批人和通知人的ID必须是有效的用户ID
4. **权限验证**: 确保审批人具有相应的审批权限
5. **数据格式**: 复杂对象会自动转换为JSON字符串

## 🚀 扩展功能

### 1. 自定义审批人类型

可以扩展支持更多审批人类型：
- 岗位审批人
- 自定义规则审批人
- 外部系统审批人

### 2. 复杂条件支持

支持更复杂的条件表达式：
- 多字段组合条件
- 时间范围条件
- 业务规则条件

### 3. 动态审批人

支持根据表单数据动态确定审批人：
- 根据金额确定审批级别
- 根据部门确定审批人
- 根据业务类型确定审批流程

## 📚 相关文档

- [DingTalkConditionConverter使用指南](./CONDITION_CONVERTER_USAGE.md)
- [流程审批集成指南](./APPROVAL_INTEGRATION_USAGE.md)
- [动态表单使用指南](./DYNAMIC_FORM_USAGE.md)
