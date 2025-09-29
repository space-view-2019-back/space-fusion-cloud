# 钉钉条件转换器使用说明

## 概述

钉钉条件转换器（`DingTalkConditionConverter`）用于将钉钉流程中的复杂条件转换为Flowable可理解的条件表达式。支持单表单和子表单的各种条件类型。

## 支持的条件类型

### 1. 条件类型枚举（ConditionTypeEnum）

- `dingtalk_user`: 发起人条件
- `select`: 单选、多选条件
- `inputNumber`: 数字输入条件

### 2. 逻辑操作符枚举（ConditionLogicEnum）

#### 数字输入框（单表单）
- `lt`: 小于
- `le`: 小于等于
- `eq`: 等于
- `ge`: 大于等于
- `gt`: 大于
- `between`: 介于两个数之间

#### 多选框（单表单）
- `eq`: 完全等于
- `contains`: 包含

#### 子表.数字输入框
- `anyGe`: 其中一个值大于等于
- `anyGt`: 其中一个值大于
- `anyEquals`: 其中一个值等于
- `anyLt`: 其中一个值小于
- `anyLe`: 其中一个值小于等于

#### 子表.单选框
- `anyEquals`: 其中一个值等于
- `anyNotEquals`: 其中一个值不等于

#### 子表.多选框
- `anyMatch`: 其中一个值完全匹配
- `anyContains`: 其中一个值包含
- `anyNotContains`: 其中一个值不包含

## 使用示例

### 1. 单表单数字条件

```json
{
  "type": "inputNumber",
  "key": "amount",
  "label": "金额",
  "value": 100,
  "logic": "gt"
}
```

转换结果：
```
execution.getVariable('amount') > 100
```

### 2. 单表单选择条件

```json
{
  "type": "select",
  "key": "status",
  "label": "状态",
  "value": "active",
  "multiple": false,
  "logic": "eq"
}
```

转换结果：
```
execution.getVariable('status') == 'active'
```

### 3. 单表单多选条件

```json
{
  "type": "select",
  "key": "tags",
  "label": "标签",
  "value": ["tag1", "tag2"],
  "multiple": true,
  "logic": "contains"
}
```

转换结果：
```
execution.getVariable('tags') != null && execution.getVariable('tags').containsAny('tag1', 'tag2')
```

### 4. 子表单数字条件

```json
{
  "type": "inputNumber",
  "key": "component_1759054770986_v8capxol6",
  "label": "子表格1.数字输入",
  "value": 222,
  "parentFieldId": "component_1759054767777_zous4588o",
  "logic": "anyEquals"
}
```

转换结果：
```
execution.getVariable('component_1759054770986_v8capxol6') != null && execution.getVariable('component_1759054770986_v8capxol6').stream().anyMatch(v -> v == 222)
```

### 5. 子表单选择条件

```json
{
  "type": "select",
  "key": "component_1759054787691_q2rxo7llp",
  "label": "子表格1.下拉选择2",
  "value": ["opkq66wi1vbfoqa8slhnob"],
  "multiple": true,
  "parentFieldId": "component_1759054767777_zous4588o",
  "logic": "anyContains"
}
```

转换结果：
```
execution.getVariable('component_1759054787691_q2rxo7llp') != null && execution.getVariable('component_1759054787691_q2rxo7llp').containsAny('opkq66wi1vbfoqa8slhnob')
```

### 6. 发起人条件

```json
{
  "type": "dingtalk_user",
  "label": "发起人",
  "value": "user123"
}
```

转换结果：
```
initiator == 'user123'
```

### 7. 介于条件

```json
{
  "type": "inputNumber",
  "key": "amount",
  "label": "金额",
  "value": [100, 200],
  "logic": "between"
}
```

转换结果：
```
execution.getVariable('amount') >= 100 && execution.getVariable('amount') <= 200
```

## 复杂条件示例

### 多个条件（AND关系）

```json
{
  "conditions": [
    [
      {
        "type": "inputNumber",
        "key": "amount",
        "label": "金额",
        "value": 100,
        "logic": "gt"
      },
      {
        "type": "select",
        "key": "status",
        "label": "状态",
        "value": "active",
        "multiple": false,
        "logic": "eq"
      }
    ]
  ]
}
```

转换结果：
```
${(execution.getVariable('amount') > 100 && execution.getVariable('status') == 'active')}
```

### 多个条件组（OR关系）

```json
{
  "conditions": [
    [
      {
        "type": "inputNumber",
        "key": "amount",
        "label": "金额",
        "value": 100,
        "logic": "gt"
      }
    ],
    [
      {
        "type": "select",
        "key": "status",
        "label": "状态",
        "value": "active",
        "multiple": false,
        "logic": "eq"
      }
    ]
  ]
}
```

转换结果：
```
${((execution.getVariable('amount') > 100) || (execution.getVariable('status') == 'active'))}
```

## 异常处理

当遇到不支持的条件类型或逻辑操作符时，转换器会抛出 `InvalidParamException` 异常：

```java
try {
    String expression = conditionConverter.convertConditions(conditions);
} catch (InvalidParamException e) {
    // 处理参数错误
    log.error("条件转换失败: {}", e.getMessage());
}
```

## 注意事项

1. **枚举验证**: 所有条件类型和逻辑操作符都使用枚举进行验证，确保类型安全
2. **异常处理**: 无效的参数会抛出 `InvalidParamException` 异常
3. **严格验证**: 不支持的条件类型会直接抛出异常，不会回退到其他处理逻辑
4. **子表单识别**: 通过 `parentFieldId` 字段判断是否为子表单条件
5. **多选处理**: 多选条件的值必须是列表类型
6. **介于条件**: 介于条件的值必须是包含两个数值的列表

## 扩展

如需添加新的条件类型或逻辑操作符：

1. 在相应的枚举类中添加新的枚举值
2. 在 `DingTalkConditionConverter` 中添加对应的转换方法
3. 添加相应的单元测试
4. 更新文档说明
