# 前端传流程数据JSON示例

## 📋 概述

本文档提供了前端传递给 `DingTalkProcessNodeParameterExtractor.extractProcessVariables()` 方法的完整JSON示例，涵盖了所有可能的流程节点类型和配置情况。

## 🏗️ 数据结构说明

### 主要参数

- **processNodeConfig**: 钉钉流程节点配置
- **formData**: 表单数据（主表数据 + 子表数据）

## 📝 完整示例

### 1. 基础流程配置示例

```json
{
  "processNodeConfig": {
    "nodeId": "start_node",
    "nodeType": "START",
    "name": "开始节点",
    "properties": {
      "formFields": ["applicant", "amount", "reason", "department"]
    },
    "children": [
      {
        "nodeId": "approver_1",
        "nodeType": "APPROVER",
        "name": "部门经理审批",
        "properties": {
          "commonApprover": "SPECIFIED_MEMBER",
          "userList": ["user001", "user002"],
          "actType": "AND",
          "approvalType": "MANUAL",
          "formFields": ["amount", "reason"]
        },
        "children": [
          {
            "nodeId": "condition_1",
            "nodeType": "CONDITION",
            "name": "金额判断",
            "properties": {
              "conditions": [
                {
                  "field": "amount",
                  "logic": "gt",
                  "value": 10000,
                  "formFields": ["amount"]
                }
              ]
            },
            "children": [
              {
                "nodeId": "approver_2",
                "nodeType": "APPROVER",
                "name": "总经理审批",
                "properties": {
                  "commonApprover": "ROLE",
                  "roleList": ["role001"],
                  "actType": "OR",
                  "approvalType": "MANUAL",
                  "formFields": ["amount", "reason", "department"]
                },
                "children": [
                  {
                    "nodeId": "notifier_1",
                    "nodeType": "NOTIFIER",
                    "name": "通知申请人",
                    "properties": {
                      "notifyType": "user",
                      "userIds": ["applicant"],
                      "formFields": ["applicant", "result"]
                    }
                  }
                ]
              }
            ]
          }
        ]
      }
    ]
  },
  "formData": {
    "applicant": "user001",
    "amount": 15000,
    "reason": "购买办公设备",
    "department": "IT部门",
    "result": "审批通过",
    "subTableData": [
      {
        "itemName": "笔记本电脑",
        "quantity": 2,
        "unitPrice": 5000,
        "totalPrice": 10000
      },
      {
        "itemName": "显示器",
        "quantity": 1,
        "unitPrice": 2000,
        "totalPrice": 2000
      }
    ]
  }
}
```

### 2. 复杂流程配置示例

```json
{
  "processNodeConfig": {
    "nodeId": "start_node",
    "nodeType": "START",
    "name": "开始节点",
    "properties": {
      "formFields": ["applicant", "amount", "reason", "department", "urgencyLevel", "projectType"]
    },
    "children": [
      {
        "nodeId": "route_1",
        "nodeType": "ROUTE",
        "name": "路由节点",
        "properties": {
          "conditions": [
            {
              "field": "projectType",
              "logic": "eq",
              "value": "IT项目",
              "formFields": ["projectType"]
            }
          ]
        },
        "children": [
          {
            "nodeId": "approver_it",
            "nodeType": "APPROVER",
            "name": "IT部门审批",
            "properties": {
              "commonApprover": "ROLE",
              "roleList": ["role_it_manager"],
              "actType": "AND",
              "approvalType": "MANUAL",
              "formFields": ["amount", "reason", "projectType"]
            },
            "children": [
              {
                "nodeId": "condition_amount",
                "nodeType": "CONDITION",
                "name": "金额条件判断",
                "properties": {
                  "conditions": [
                    {
                      "field": "amount",
                      "logic": "ge",
                      "value": 50000,
                      "formFields": ["amount"]
                    },
                    {
                      "field": "urgencyLevel",
                      "logic": "in",
                      "value": [2, 3],
                      "formFields": ["urgencyLevel"]
                    }
                  ]
                },
                "children": [
                  {
                    "nodeId": "approver_finance",
                    "nodeType": "APPROVER",
                    "name": "财务审批",
                    "properties": {
                      "commonApprover": "ROLE",
                      "roleList": ["role_finance_manager", "role_cfo"],
                      "actType": "OR",
                      "approvalType": "MANUAL",
                      "formFields": ["amount", "reason", "department"]
                    },
                    "children": [
                      {
                        "nodeId": "approver_ceo",
                        "nodeType": "APPROVER",
                        "name": "CEO审批",
                        "properties": {
                          "commonApprover": "SPECIFIED_MEMBER",
                          "userList": ["user_ceo"],
                          "actType": "AND",
                          "approvalType": "MANUAL",
                          "formFields": ["amount", "reason", "projectType", "urgencyLevel"]
                        }
                      }
                    ]
                  }
                ]
              }
            ]
          }
        ]
      },
      {
        "nodeId": "approver_general",
        "nodeType": "APPROVER",
        "name": "通用审批",
        "properties": {
          "commonApprover": "SELF",
          "actType": "DEFAULT",
          "approvalType": "MANUAL",
          "formFields": ["amount", "reason"]
        },
        "children": [
          {
            "nodeId": "notifier_all",
            "nodeType": "NOTIFIER",
            "name": "通知相关人员",
            "properties": {
              "notifyType": "role",
              "roleIds": ["role_manager", "role_director"],
              "formFields": ["applicant", "result", "department"]
            }
          }
        ]
      }
    ]
  },
  "formData": {
    "applicant": "user001",
    "amount": 75000,
    "reason": "IT基础设施升级项目",
    "department": "IT部门",
    "urgencyLevel": 2,
    "projectType": "IT项目",
    "result": "审批通过",
    "approvalComment": "项目符合公司战略规划",
    "subTableData": [
      {
        "itemName": "服务器设备",
        "quantity": 5,
        "unitPrice": 10000,
        "totalPrice": 50000,
        "specification": "Dell PowerEdge R750"
      },
      {
        "itemName": "网络设备",
        "quantity": 10,
        "unitPrice": 2000,
        "totalPrice": 20000,
        "specification": "Cisco Catalyst 2960"
      },
      {
        "itemName": "软件许可",
        "quantity": 1,
        "unitPrice": 5000,
        "totalPrice": 5000,
        "specification": "Windows Server 2022"
      }
    ]
  }
}
```

### 3. 多条件复杂判断示例

```json
{
  "processNodeConfig": {
    "nodeId": "start_node",
    "nodeType": "START",
    "name": "开始节点",
    "properties": {
      "formFields": ["applicant", "amount", "reason", "department", "category", "region"]
    },
    "children": [
      {
        "nodeId": "condition_complex",
        "nodeType": "CONDITION",
        "name": "复杂条件判断",
        "properties": {
          "conditions": [
            {
              "field": "amount",
              "logic": "gt",
              "value": 100000,
              "formFields": ["amount"]
            },
            {
              "field": "category",
              "logic": "in",
              "value": ["设备采购", "软件采购", "服务采购"],
              "formFields": ["category"]
            },
            {
              "field": "region",
              "logic": "eq",
              "value": "华东区",
              "formFields": ["region"]
            }
          ]
        },
        "children": [
          {
            "nodeId": "approver_regional",
            "nodeType": "APPROVER",
            "name": "区域经理审批",
            "properties": {
              "approvalType": "role",
              "actType": "AND",
              "roleIds": ["role_regional_manager"],
              "formFields": ["amount", "reason", "region"]
            },
            "children": [
              {
                "nodeId": "approver_category",
                "nodeType": "APPROVER",
                "name": "品类经理审批",
                "properties": {
                  "approvalType": "role",
                  "actType": "OR",
                  "roleIds": ["role_category_manager", "role_procurement_manager"],
                  "formFields": ["amount", "reason", "category"]
                },
                "children": [
                  {
                    "nodeId": "approver_final",
                    "nodeType": "APPROVER",
                    "name": "最终审批",
                    "properties": {
                      "approvalType": "user",
                      "actType": "AND",
                      "userIds": ["user_cfo", "user_ceo"],
                      "formFields": ["amount", "reason", "department", "category", "region"]
                    }
                  }
                ]
              }
            ]
          }
        ]
      }
    ]
  },
  "formData": {
    "applicant": "user001",
    "amount": 150000,
    "reason": "华东区设备采购项目",
    "department": "采购部",
    "category": "设备采购",
    "region": "华东区",
    "result": "审批通过",
    "approvalComment": "符合采购预算和区域规划",
    "subTableData": [
      {
        "itemName": "生产设备",
        "quantity": 3,
        "unitPrice": 40000,
        "totalPrice": 120000,
        "specification": "自动化生产线设备",
        "supplier": "设备供应商A"
      },
      {
        "itemName": "检测设备",
        "quantity": 2,
        "unitPrice": 15000,
        "totalPrice": 30000,
        "specification": "质量检测设备",
        "supplier": "检测设备供应商B"
      }
    ]
  }
}
```

### 4. 包含所有节点类型的完整示例

```json
{
  "processNodeConfig": {
    "nodeId": "start_node",
    "nodeType": "START",
    "name": "开始节点",
    "properties": {
      "formFields": ["applicant", "amount", "reason", "department", "projectType", "urgencyLevel", "region", "category"]
    },
    "children": [
      {
        "nodeId": "route_1",
        "nodeType": "ROUTE",
        "name": "项目类型路由",
        "properties": {
          "conditions": [
            {
              "field": "projectType",
              "logic": "eq",
              "value": "IT项目",
              "formFields": ["projectType"]
            }
          ]
        },
        "children": [
          {
            "nodeId": "approver_it_dept",
            "nodeType": "APPROVER",
            "name": "IT部门审批",
            "properties": {
              "approvalType": "department",
              "actType": "AND",
              "departmentIds": ["dept_it"],
              "formFields": ["amount", "reason", "projectType"]
            },
            "children": [
              {
                "nodeId": "condition_amount_check",
                "nodeType": "CONDITION",
                "name": "金额检查",
                "properties": {
                  "conditions": [
                    {
                      "field": "amount",
                      "logic": "ge",
                      "value": 10000,
                      "formFields": ["amount"]
                    }
                  ]
                },
                "children": [
                  {
                    "nodeId": "approver_finance",
                    "nodeType": "APPROVER",
                    "name": "财务审批",
                    "properties": {
                      "approvalType": "role",
                      "actType": "OR",
                      "roleIds": ["role_finance_manager", "role_finance_director"],
                      "formFields": ["amount", "reason", "department"]
                    },
                    "children": [
                      {
                        "nodeId": "condition_urgency",
                        "nodeType": "CONDITION",
                        "name": "紧急程度判断",
                        "properties": {
                          "conditions": [
                            {
                              "field": "urgencyLevel",
                              "logic": "eq",
                              "value": 3,
                              "formFields": ["urgencyLevel"]
                            }
                          ]
                        },
                        "children": [
                          {
                            "nodeId": "approver_ceo",
                            "nodeType": "APPROVER",
                            "name": "CEO审批",
                            "properties": {
                              "approvalType": "user",
                              "actType": "AND",
                              "userIds": ["user_ceo"],
                              "formFields": ["amount", "reason", "projectType", "urgencyLevel"]
                            },
                            "children": [
                              {
                                "nodeId": "notifier_ceo",
                                "nodeType": "NOTIFIER",
                                "name": "CEO通知",
                                "properties": {
                                  "notifyType": "user",
                                  "userIds": ["user_ceo", "user_cfo"],
                                  "formFields": ["applicant", "result", "amount"]
                                }
                              }
                            ]
                          }
                        ]
                      },
                      {
                        "nodeId": "notifier_finance",
                        "nodeType": "NOTIFIER",
                        "name": "财务通知",
                        "properties": {
                          "notifyType": "role",
                          "roleIds": ["role_finance_manager"],
                          "formFields": ["applicant", "result", "amount"]
                        }
                      }
                    ]
                  }
                ]
              }
            ]
          }
        ]
      },
      {
        "nodeId": "approver_general",
        "nodeType": "APPROVER",
        "name": "通用审批",
        "properties": {
          "approvalType": "common",
          "actType": "AND",
          "formFields": ["amount", "reason"]
        },
        "children": [
          {
            "nodeId": "notifier_general",
            "nodeType": "NOTIFIER",
            "name": "通用通知",
            "properties": {
              "notifyType": "role",
              "roleIds": ["role_manager"],
              "formFields": ["applicant", "result"]
            }
          }
        ]
      }
    ]
  },
  "formData": {
    "applicant": "user001",
    "amount": 25000,
    "reason": "IT基础设施升级项目",
    "department": "IT部门",
    "projectType": "IT项目",
    "urgencyLevel": 3,
    "region": "华东区",
    "category": "设备采购",
    "result": "审批通过",
    "approvalComment": "项目符合公司战略规划，紧急程度高",
    "subTableData": [
      {
        "itemName": "服务器设备",
        "quantity": 2,
        "unitPrice": 8000,
        "totalPrice": 16000,
        "specification": "Dell PowerEdge R750",
        "supplier": "戴尔公司",
        "warranty": "3年"
      },
      {
        "itemName": "网络设备",
        "quantity": 5,
        "unitPrice": 1500,
        "totalPrice": 7500,
        "specification": "Cisco Catalyst 2960",
        "supplier": "思科公司",
        "warranty": "5年"
      },
      {
        "itemName": "软件许可",
        "quantity": 1,
        "unitPrice": 1500,
        "totalPrice": 1500,
        "specification": "Windows Server 2022",
        "supplier": "微软公司",
        "warranty": "1年"
      }
    ]
  }
}
```

## 🔧 节点类型详解

### 1. START节点
```json
{
  "nodeId": "start_node",
  "nodeType": "START",
  "name": "开始节点",
  "properties": {
    "formFields": ["applicant", "amount", "reason"]
  }
}
```

### 2. APPROVER节点

#### 2.1 新格式配置（推荐）
```json
{
  "nodeId": "approver_1",
  "nodeType": "APPROVER",
  "name": "审批节点",
  "properties": {
    "commonApprover": "SPECIFIED_MEMBER",  // 审批人类型：SPECIFIED_MEMBER, SELF, ROLE
    "userList": ["user001", "user002"],    // 指定成员列表
    "actType": "AND",                      // 审批方式：AND(会签), OR(或签), DEFAULT(依次)
    "approvalType": "MANUAL",              // 审批类型：MANUAL(人工), AUTO(自动)
    "formFields": ["amount", "reason"]     // 需要审批的表单字段
  }
}
```

#### 2.2 角色审批配置
```json
{
  "nodeId": "approver_role",
  "nodeType": "APPROVER",
  "name": "角色审批",
  "properties": {
    "commonApprover": "ROLE",
    "roleList": ["role_manager", "role_director"],
    "actType": "OR",
    "approvalType": "MANUAL",
    "formFields": ["amount", "reason"]
  }
}
```

#### 2.3 发起人审批配置
```json
{
  "nodeId": "approver_self",
  "nodeType": "APPROVER",
  "name": "发起人审批",
  "properties": {
    "commonApprover": "SELF",
    "actType": "DEFAULT",
    "approvalType": "MANUAL",
    "formFields": ["amount", "reason"]
  }
}
```

#### 2.4 旧格式兼容配置
```json
{
  "nodeId": "approver_legacy",
  "nodeType": "APPROVER",
  "name": "兼容审批",
  "properties": {
    "approvalType": "user",        // 审批人类型：user, role, department, common
    "actType": "AND",              // 审批方式：AND, OR
    "userIds": ["user001", "user002"],  // 用户ID列表
    "roleIds": ["role001"],        // 角色ID列表
    "departmentIds": ["dept001"],  // 部门ID列表
    "formFields": ["amount", "reason"]  // 需要审批的表单字段
  }
}
```

### 3. CONDITION节点
```json
{
  "nodeId": "condition_1",
  "nodeType": "CONDITION",
  "name": "条件节点",
  "properties": {
    "conditions": [
      {
        "field": "amount",         // 条件字段
        "logic": "gt",            // 逻辑操作符：eq, ne, gt, ge, lt, le, in, notIn, like, notLike
        "value": 10000,           // 条件值
        "formFields": ["amount"]  // 相关表单字段
      }
    ]
  }
}
```

### 4. ROUTE节点
```json
{
  "nodeId": "route_1",
  "nodeType": "ROUTE",
  "name": "路由节点",
  "properties": {
    "conditions": [
      {
        "field": "projectType",
        "logic": "eq",
        "value": "IT项目",
        "formFields": ["projectType"]
      }
    ]
  }
}
```

### 5. NOTIFIER节点
```json
{
  "nodeId": "notifier_1",
  "nodeType": "NOTIFIER",
  "name": "通知节点",
  "properties": {
    "notifyType": "user",         // 通知类型：user, role, department
    "userIds": ["user001"],       // 用户ID列表
    "roleIds": ["role001"],       // 角色ID列表
    "departmentIds": ["dept001"], // 部门ID列表
    "formFields": ["applicant", "result"]  // 通知相关字段
  }
}
```

## 📊 表单数据类型示例

### 1. 基础数据类型
```json
{
  "formData": {
    "applicant": "user001",           // 字符串
    "amount": 15000,                  // 数字
    "reason": "购买办公设备",          // 字符串
    "department": "IT部门",           // 字符串
    "urgencyLevel": 2,                // 数字
    "projectType": "IT项目",          // 字符串
    "region": "华东区",               // 字符串
    "category": "设备采购",           // 字符串
    "result": "审批通过",             // 字符串
    "approvalComment": "项目符合公司战略规划",  // 字符串
    "isUrgent": true,                 // 布尔值
    "approvalDate": "2025-01-15",     // 日期字符串
    "subTableData": []                // 数组
  }
}
```

### 2. 子表数据示例
```json
{
  "subTableData": [
    {
      "itemName": "笔记本电脑",        // 字符串
      "quantity": 2,                  // 数字
      "unitPrice": 5000,              // 数字
      "totalPrice": 10000,            // 数字
      "specification": "Dell XPS 13", // 字符串
      "supplier": "戴尔公司",          // 字符串
      "warranty": "3年",              // 字符串
      "isRequired": true,             // 布尔值
      "orderDate": "2025-01-15"       // 日期字符串
    },
    {
      "itemName": "显示器",
      "quantity": 1,
      "unitPrice": 2000,
      "totalPrice": 2000,
      "specification": "Dell U2720Q",
      "supplier": "戴尔公司",
      "warranty": "3年",
      "isRequired": false,
      "orderDate": "2025-01-15"
    }
  ]
}
```

## 🔍 条件表达式详解

### 1. 逻辑操作符
```json
{
  "conditions": [
    {
      "field": "amount",
      "logic": "eq",        // 等于
      "value": 10000,
      "formFields": ["amount"]
    },
    {
      "field": "amount",
      "logic": "ne",        // 不等于
      "value": 0,
      "formFields": ["amount"]
    },
    {
      "field": "amount",
      "logic": "gt",        // 大于
      "value": 10000,
      "formFields": ["amount"]
    },
    {
      "field": "amount",
      "logic": "ge",        // 大于等于
      "value": 10000,
      "formFields": ["amount"]
    },
    {
      "field": "amount",
      "logic": "lt",        // 小于
      "value": 100000,
      "formFields": ["amount"]
    },
    {
      "field": "amount",
      "logic": "le",        // 小于等于
      "value": 100000,
      "formFields": ["amount"]
    },
    {
      "field": "projectType",
      "logic": "in",        // 包含
      "value": ["IT项目", "设备采购", "软件采购"],
      "formFields": ["projectType"]
    },
    {
      "field": "projectType",
      "logic": "notIn",     // 不包含
      "value": ["其他项目"],
      "formFields": ["projectType"]
    },
    {
      "field": "reason",
      "logic": "like",      // 模糊匹配
      "value": "设备",
      "formFields": ["reason"]
    },
    {
      "field": "reason",
      "logic": "notLike",   // 不模糊匹配
      "value": "测试",
      "formFields": ["reason"]
    }
  ]
}
```

### 2. 复杂条件组合
```json
{
  "conditions": [
    {
      "field": "amount",
      "logic": "ge",
      "value": 10000,
      "formFields": ["amount"]
    },
    {
      "field": "urgencyLevel",
      "logic": "in",
      "value": [2, 3],
      "formFields": ["urgencyLevel"]
    },
    {
      "field": "projectType",
      "logic": "eq",
      "value": "IT项目",
      "formFields": ["projectType"]
    }
  ]
}
```

## 🎯 审批人类型详解

### 1. 新格式审批人配置（推荐）

#### 1.1 指定成员审批 (SPECIFIED_MEMBER)
```json
{
  "commonApprover": "SPECIFIED_MEMBER",
  "userList": ["user001", "user002", "user003"],
  "actType": "AND",
  "approvalType": "MANUAL",
  "formFields": ["amount", "reason"]
}
```

#### 1.2 角色审批 (ROLE)
```json
{
  "commonApprover": "ROLE",
  "roleList": ["role_manager", "role_director"],
  "actType": "OR",
  "approvalType": "MANUAL",
  "formFields": ["amount", "reason"]
}
```

#### 1.3 发起人审批 (SELF)
```json
{
  "commonApprover": "SELF",
  "actType": "DEFAULT",
  "approvalType": "MANUAL",
  "formFields": ["amount", "reason"]
}
```

### 2. 审批方式详解

#### 2.1 会签 (AND)
```json
{
  "actType": "AND",
  "completionCondition": "${nrOfCompletedInstances == nrOfActiveInstances}"
}
```
- **说明**: 所有审批人都需要审批才能通过
- **BPMN表达式**: `${nrOfCompletedInstances == nrOfActiveInstances}`

#### 2.2 或签 (OR)
```json
{
  "actType": "OR",
  "completionCondition": "${nrOfCompletedInstances >= 1}"
}
```
- **说明**: 任意一个审批人审批即可通过
- **BPMN表达式**: `${nrOfCompletedInstances >= 1}`

#### 2.3 依次审批 (DEFAULT)
```json
{
  "actType": "DEFAULT"
}
```
- **说明**: 按顺序依次审批，默认行为
- **BPMN表达式**: 无特殊配置

### 3. 审批类型详解

#### 3.1 人工审批 (MANUAL)
```json
{
  "approvalType": "MANUAL",
  "formKey": "manual"
}
```
- **说明**: 需要人工审批，设置表单键
- **BPMN配置**: `flowable:formKey="manual"`

#### 3.2 自动审批 (AUTO)
```json
{
  "approvalType": "AUTO"
}
```
- **说明**: 自动审批，无需人工干预
- **BPMN配置**: 由BPMN转换器处理

### 4. 旧格式兼容配置

#### 4.1 用户审批 (user)
```json
{
  "approvalType": "user",
  "actType": "AND",
  "userIds": ["user001", "user002", "user003"],
  "formFields": ["amount", "reason"]
}
```

#### 4.2 角色审批 (role)
```json
{
  "approvalType": "role",
  "actType": "OR",
  "roleIds": ["role_manager", "role_director"],
  "formFields": ["amount", "reason"]
}
```

#### 4.3 部门审批 (department)
```json
{
  "approvalType": "department",
  "actType": "AND",
  "departmentIds": ["dept_it", "dept_finance"],
  "formFields": ["amount", "reason"]
}
```

#### 4.4 通用审批 (common)
```json
{
  "approvalType": "common",
  "actType": "AND",
  "formFields": ["amount", "reason"]
}
```

## 📋 通知人类型详解

### 1. 用户通知 (user)
```json
{
  "notifyType": "user",
  "userIds": ["user001", "user002"],
  "formFields": ["applicant", "result"]
}
```

### 2. 角色通知 (role)
```json
{
  "notifyType": "role",
  "roleIds": ["role_manager", "role_director"],
  "formFields": ["applicant", "result"]
}
```

### 3. 部门通知 (department)
```json
{
  "notifyType": "department",
  "departmentIds": ["dept_it", "dept_finance"],
  "formFields": ["applicant", "result"]
}
```

## ⚠️ 注意事项

### 1. 数据格式要求
- 所有ID字段必须是字符串类型
- 数字字段必须是数字类型
- 布尔字段必须是布尔类型
- 日期字段建议使用字符串格式

### 2. 必填字段
- `nodeId`: 节点ID，必须唯一
- `nodeType`: 节点类型，必须是有效的枚举值
- `properties`: 节点属性，不能为空

### 3. 审批人配置

#### 3.1 新格式配置（推荐）
- **commonApprover**: 审批人类型，支持 `SPECIFIED_MEMBER`、`SELF`、`ROLE`
- **userList**: 指定成员列表，当 `commonApprover` 为 `SPECIFIED_MEMBER` 时必填
- **roleList**: 角色列表，当 `commonApprover` 为 `ROLE` 时必填
- **actType**: 审批方式，支持 `AND`（会签）、`OR`（或签）、`DEFAULT`（依次）
- **approvalType**: 审批类型，支持 `MANUAL`（人工）、`AUTO`（自动）

#### 3.2 旧格式兼容配置
- 审批人类型必须与对应的ID列表匹配
- 用户审批必须提供 `userIds`
- 角色审批必须提供 `roleIds`
- 部门审批必须提供 `departmentIds`

### 4. 格式兼容性说明

#### 4.1 新格式优先原则
- 系统优先处理新格式配置（`commonApprover` + `userList`/`roleList`）
- 如果新格式不存在，则回退到旧格式处理
- 两种格式可以同时存在，但新格式优先级更高

#### 4.2 转换逻辑
- **新格式** → **BPMN表达式**：
  - `SPECIFIED_MEMBER` + `userList` → `candidateUsers="${userList}"`
  - `ROLE` + `roleList` → `candidateGroups="role1,role2"`
  - `SELF` → `assignee="${initiator}"`

- **旧格式** → **BPMN表达式**：
  - `userIds` → `candidateUsers="user1,user2"`
  - `roleIds` → `candidateGroups="role1,role2"`
  - `departmentIds` → 转换为角色处理

#### 4.3 审批方式转换
- `actType: "AND"` → `completionCondition: "${nrOfCompletedInstances == nrOfActiveInstances}"`
- `actType: "OR"` → `completionCondition: "${nrOfCompletedInstances >= 1}"`
- `actType: "DEFAULT"` → 无特殊配置

#### 4.4 审批类型转换
- `approvalType: "MANUAL"` → `formKey: "manual"`
- `approvalType: "AUTO"` → 由BPMN转换器处理

### 5. 条件表达式
- 条件字段必须在表单数据中存在
- 逻辑操作符必须是有效的枚举值
- 条件值类型必须与字段类型匹配

### 6. 表单字段
- `formFields` 数组中的字段必须在表单数据中存在
- 支持主表字段和子表字段
- 子表字段使用 `subTableData.fieldName` 格式

## 🚀 最佳实践

### 1. 节点设计
- 保持节点ID的唯一性和可读性
- 合理设置节点名称，便于理解
- 避免过深的嵌套结构

### 2. 条件设计
- 使用简单明确的条件表达式
- 避免过于复杂的条件组合
- 确保条件字段在表单数据中存在

### 3. 审批人配置

#### 3.1 新格式使用建议（推荐）
- **优先使用新格式**：`commonApprover` + `userList`/`roleList`
- **明确审批人类型**：根据业务需求选择合适的 `commonApprover` 值
- **合理设置审批方式**：
  - 重要决策使用 `AND`（会签）
  - 日常审批使用 `OR`（或签）
  - 简单流程使用 `DEFAULT`（依次）

#### 3.2 审批人范围控制
- 避免审批人范围过大或过小
- 考虑审批人的实际权限和可用性
- 合理设置审批人数量，避免流程阻塞

#### 3.3 兼容性考虑
- 新项目建议直接使用新格式
- 现有项目可以逐步迁移到新格式
- 保持新旧格式的一致性，避免混用

### 4. 表单数据
- 保持数据结构的一致性
- 使用有意义字段名称
- 合理组织子表数据

### 5. 性能优化
- 避免过多的条件判断
- 合理设置审批人数量
- 优化表单数据结构

### 6. 迁移建议

#### 6.1 从旧格式迁移到新格式
```json
// 旧格式
{
  "approvalType": "user",
  "userIds": ["user001", "user002"],
  "actType": "AND"
}

// 新格式
{
  "commonApprover": "SPECIFIED_MEMBER",
  "userList": ["user001", "user002"],
  "actType": "AND",
  "approvalType": "MANUAL"
}
```

#### 6.2 迁移步骤
1. 识别现有流程中的审批人配置
2. 将 `approvalType` 映射到 `commonApprover`
3. 将对应的ID列表映射到 `userList`/`roleList`
4. 添加 `approvalType` 字段（通常为 `MANUAL`）
5. 测试验证转换结果

## 📋 枚举类型参考

### 1. 节点类型枚举 (DingTalkNodeTypeEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `START` | `"start"` | 开始节点 | 流程的起始节点 |
| `APPROVER` | `"approver"` | 审批节点 | 需要人工审批的节点 |
| `ROUTE` | `"route"` | 路由节点 | 用于流程分支的路由节点 |
| `CONDITION` | `"condition"` | 条件节点 | 基于条件进行分支的节点 |
| `NOTIFIER` | `"notifier"` | 抄送节点 | 仅用于通知的节点 |
| `AUDIT` | `"audit"` | 办理节点 | 需要办理的节点 |

### 2. 审批人类型枚举 (DingTalkCommonApproverEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `SPECIFIED_MEMBER` | `"specifiedMember"` | 指定成员 | 指定具体的用户进行审批 |
| `SELF` | `"self"` | 自己 | 发起人自己进行审批 |
| `ROLE` | `"role"` | 角色 | 指定角色进行审批 |

### 3. 审批方式枚举 (DingTalkActTypeEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `DEFAULT` | `"default"` | 依次审批 | 按顺序依次审批（默认） |
| `AND` | `"and"` | 会签 | 所有审批人都需要审批 |
| `OR` | `"or"` | 或签 | 任意一个审批人审批即可 |

### 4. 审批类型枚举 (DingTalkApprovalTypeEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `MANUAL` | `"MANUAL"` | 人工审批 | 需要人工审批 |
| `AUTO_AGREE` | `"AUTO_AGREE"` | 自动通过 | 自动通过审批 |
| `AUTO_REFUSE` | `"AUTO_REFUSE"` | 自动拒绝 | 自动拒绝审批 |

### 5. 条件类型枚举 (ConditionTypeEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `DINGTALK_USER` | `"dingtalk_user"` | 发起人 | 基于发起人的条件 |
| `SELECT` | `"select"` | 单选、多选 | 基于选择控件的条件 |
| `INPUT_NUMBER` | `"inputNumber"` | 数字输入 | 基于数字输入控件的条件 |

### 6. 条件逻辑操作符枚举 (ConditionLogicEnum)

#### 6.1 数字输入框操作符

| 枚举值 | 类型码 | 描述 | 适用控件 |
|--------|--------|------|----------|
| `LT` | `"lt"` | 小于 | 数字输入框 |
| `LE` | `"le"` | 小于等于 | 数字输入框 |
| `EQ` | `"eq"` | 等于 | 数字输入框 |
| `GE` | `"ge"` | 大于等于 | 数字输入框 |
| `GT` | `"gt"` | 大于 | 数字输入框 |
| `BETWEEN` | `"between"` | 介于两个数之间 | 数字输入框 |

#### 6.2 多选框操作符

| 枚举值 | 类型码 | 描述 | 适用控件 |
|--------|--------|------|----------|
| `CONTAINS` | `"contains"` | 包含 | 多选框 |

#### 6.3 子表数字输入框操作符

| 枚举值 | 类型码 | 描述 | 适用控件 |
|--------|--------|------|----------|
| `ANY_GE` | `"anyGe"` | 其中一个值大于等于 | 子表数字输入框 |
| `ANY_GT` | `"anyGt"` | 其中一个值大于 | 子表数字输入框 |
| `ANY_EQUALS` | `"anyEquals"` | 其中一个值等于 | 子表数字输入框 |
| `ANY_LT` | `"anyLt"` | 其中一个值小于 | 子表数字输入框 |
| `ANY_LE` | `"anyLe"` | 其中一个值小于等于 | 子表数字输入框 |

#### 6.4 子表单选框操作符

| 枚举值 | 类型码 | 描述 | 适用控件 |
|--------|--------|------|----------|
| `ANY_NOT_EQUALS` | `"anyNotEquals"` | 其中一个值不等于 | 子表单选框 |

#### 6.5 子表多选框操作符

| 枚举值 | 类型码 | 描述 | 适用控件 |
|--------|--------|------|----------|
| `ANY_MATCH` | `"anyMatch"` | 其中一个值完全匹配 | 子表多选框 |
| `ANY_CONTAINS` | `"anyContains"` | 其中一个值包含 | 子表多选框 |
| `ANY_NOT_CONTAINS` | `"anyNotContains"` | 其中一个值不包含 | 子表多选框 |

### 7. 表单控件类型枚举 (FormControlType)

| 枚举值 | 类型码 | 描述 | 数据库类型 |
|--------|--------|------|------------|
| `SINGLE_TEXT` | `"single_text"` | 单行输入框 | varchar |
| `MULTI_TEXT` | `"multi_text"` | 多行输入框 | text |
| `NUMBER` | `"number"` | 数字输入框 | decimal |
| `RADIO` | `"radio"` | 单选框 | varchar |
| `CHECKBOX` | `"checkbox"` | 多选框 | text |
| `DROPDOWN_SINGLE` | `"dropdown_single"` | 下拉框单选 | varchar |
| `DROPDOWN_MULTI` | `"dropdown_multi"` | 下拉框多选 | text |
| `DATE` | `"date"` | 日期 | timestamp |
| `DATE_RANGE` | `"date_range"` | 日期区间 | text |
| `DESCRIPTION` | `"description"` | 说明文字 | text |
| `PHONE` | `"phone"` | 电话 | varchar |
| `TIME_SWITCH` | `"time_switch"` | 开关时间 | text |
| `RESPONSIBLE_PERSON` | `"responsible_person"` | 负责人 | varchar |
| `DEPARTMENT` | `"department"` | 部门单选 | varchar |
| `DEPARTMENT_MULTI` | `"department_multi"` | 部门多选 | text |
| `CONTACT_PERSON` | `"contact_person"` | 联系人单选 | varchar |
| `CONTACT_PERSON_MULTI` | `"contact_person_multi"` | 联系人多选 | text |
| `TABLE` | `"table"` | 表格控件 | text |
| `IMAGE` | `"image"` | 图片上传 | text |
| `ATTACHMENT` | `"attachment"` | 附件上传 | text |

### 8. 流程审批状态枚举 (ProcessApprovalStatusEnum)

| 枚举值 | 状态码 | 描述 | 说明 |
|--------|--------|------|------|
| `DRAFT` | `0` | 草稿 | 流程尚未启动，仅保存了数据 |
| `STARTED` | `1` | 已启动 | 流程实例已创建并启动 |
| `IN_PROGRESS` | `2` | 审批中 | 流程正在进行中，有活动的任务节点 |
| `SUSPENDED` | `3` | 已暂停 | 流程已被暂停 |
| `COMPLETED` | `4` | 已完成 | 流程已正常结束 |
| `REJECTED` | `5` | 已拒绝 | 流程在某个审批节点被拒绝 |
| `CANCELLED` | `6` | 已撤销 | 流程被申请人或管理员撤销 |
| `TERMINATED` | `7` | 异常终止 | 流程因异常情况终止 |
| `ROLLBACK` | `8` | 已回退 | 流程被回退到之前的节点 |
| `WAITING_CONDITION` | `9` | 等待条件 | 流程在条件网关等待条件满足 |
| `WAITING_SIGNAL` | `10` | 等待信号 | 流程在信号事件等待外部信号 |
| `WAITING_MESSAGE` | `11` | 等待消息 | 流程在消息事件等待外部消息 |
| `WAITING_TIMER` | `12` | 等待定时 | 流程在定时器事件等待时间到达 |

### 9. 表单状态枚举 (FormStatusEnum)

| 枚举值 | 状态码 | 描述 | 说明 |
|--------|--------|------|------|
| `DRAFT` | `0` | 草稿 | 表单处于草稿状态 |
| `RELEASED` | `1` | 已发布 | 表单已发布，可以使用 |
| `DISABLED` | `2` | 已禁用 | 表单已被禁用 |

### 10. 流程业务类型枚举 (ProcessBusTypeEnum)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `LOW_CODE_BUSINESS` | `0` | 低代码业务 | 低代码平台业务类型 |

### 11. 动态表单发起人权限类型枚举 (DynamicFormInitiatorPermissionType)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `ALL` | `1` | 所有人 | 所有人都可以发起 |
| `SPECIFIC` | `2` | 指定成员/组织 | 只有指定成员/组织可以发起 |

### 12. 动态表单管理员权限类型枚举 (DynamicFormAdminPermissionType)

| 枚举值 | 类型码 | 描述 | 说明 |
|--------|--------|------|------|
| `ALL_OA_ADMIN` | `1` | 全部OA管理员 | 所有OA管理员都有权限 |
| `SPECIFIC_OA_ADMIN` | `2` | 指定OA管理员 | 只有指定的OA管理员有权限 |

## 📚 总结

本文档提供了完整的前端传流程数据JSON示例，涵盖了所有可能的节点类型、配置情况和数据格式。通过参考这些示例，可以确保前端传递的数据能够被 `DingTalkProcessNodeParameterExtractor` 正确解析和处理。

### 主要更新内容

1. **新格式支持**：添加了 `commonApprover` + `userList`/`roleList` 的新格式配置
2. **兼容性说明**：详细说明了新旧格式的兼容性和转换逻辑
3. **审批方式详解**：明确了 `actType` 与 BPMN 表达式的对应关系
4. **审批类型详解**：说明了 `approvalType` 与 `formKey` 的转换关系
5. **迁移指南**：提供了从旧格式到新格式的迁移建议
6. **枚举类型参考**：添加了完整的枚举类型列表，包括：
   - 节点类型枚举 (6种)
   - 审批相关枚举 (3种类型)
   - 条件相关枚举 (2种类型，包含20+操作符)
   - 表单控件类型枚举 (20种控件)
   - 流程状态枚举 (13种状态)
   - 权限类型枚举 (4种权限类型)

### 使用建议

- **新项目**：建议直接使用新格式配置，享受更好的类型安全和转换逻辑
- **现有项目**：可以逐步迁移到新格式，系统完全兼容旧格式
- **混合使用**：新旧格式可以同时存在，新格式优先级更高
- **枚举类型使用**：
  - 前端开发时请严格按照枚举类型参考中的类型码进行配置
  - 所有枚举值都区分大小写，请确保使用正确的格式
  - 条件逻辑操作符需要根据控件类型选择合适的使用范围
  - 流程状态枚举可用于前端状态显示和业务逻辑判断

### 枚举类型使用注意事项

1. **类型码格式**：所有枚举的类型码都是字符串，需要加引号
2. **大小写敏感**：枚举值区分大小写，如 `"MANUAL"` 不能写成 `"manual"`
3. **条件操作符**：不同控件类型支持不同的操作符，请参考适用控件列
4. **状态流转**：流程状态有固定的流转规则，请参考状态说明
5. **权限配置**：权限类型枚举用于配置表单的发起和管理权限

建议在实际使用中根据具体业务需求调整配置，并遵循最佳实践原则，以确保流程配置的合理性和可维护性。
