# 表格联动配置映射文档

## 📋 图中界面元素与代码配置的映射关系

### 1. **数据联动设置** → `TableLinkageConfigDTO`

| 界面元素 | 对应字段 | 类型 | 说明 | 示例值 |
|---------|---------|------|------|--------|
| 联动应用 | `linkageApplication` | String | 联动所属的应用系统 | "OA审批" |
| 联动条件 | `linkageCondition` | String | 联动的业务条件描述 | "办公用品申请" |

### 2. **满足以下条件时** → `triggerConditions`

| 界面元素 | 对应字段 | 类型 | 说明 | 示例值 |
|---------|---------|------|------|--------|
| 字段名（如：物品用途） | `fieldName` | String | 触发条件的字段名称 | "item_usage" |
| 操作符（等于） | `operator` | String | 条件判断操作符 | "equals" |
| 条件值（当前表单字段） | `valueType` | String | 条件值的类型 | "current_field_value" |
| 具体值（事行输入值11） | `conditionValue` | Object | 具体的条件值 | "office" |

### 3. **触发以下联动** → `linkageActions`

| 界面功能 | 对应字段 | 类型 | 说明 | 示例值 |
|---------|---------|------|------|--------|
| 表格 | `actionType` | String | 联动动作类型 | "filter_options" |
| 取值 | `targetField` | String | 目标字段名 | "item_name" |
| 自定义 | `actionParams` | Map | 动作参数配置 | filterRule配置 |

### 4. **子级数据联动** → `subDataLinkages`

| 界面元素 | 对应字段 | 类型 | 说明 | 示例值 |
|---------|---------|------|------|--------|
| 显示为 | `displayMode` | String | 显示模式 | "auto_fill" |
| 物品名称 | `subFieldName` | String | 子级字段名 | "unit_price" |
| 的值 | `dataSource` | String | 数据来源 | "api" |

## 🔧 完整配置示例

### **图中界面对应的JSON配置**
```json
{
  "linkageName": "物品用途联动物品名称",
  "linkageApplication": "OA审批",
  "linkageCondition": "办公用品申请",
  "sourceColumn": "item_usage",
  "targetColumn": "item_name",
  "linkageType": "option_filter",
  "triggerConditions": [
    {
      "fieldName": "item_usage",
      "fieldLabel": "物品用途",
      "operator": "equals",
      "conditionValue": "current_field_value",
      "valueType": "current_field_value",
      "logicOperator": "AND"
    }
  ],
  "linkageActions": [
    {
      "actionType": "filter_options",
      "targetField": "item_name",
      "actionDescription": "根据物品用途过滤可选的物品名称",
      "actionParams": {
        "filterRule": {
          "office": [
            {"value": "pen", "label": "签字笔"},
            {"value": "paper", "label": "A4纸"}
          ]
        }
      }
    }
  ],
  "enableSubDataLinkage": true,
  "subDataLinkages": [
    {
      "subFieldName": "unit_price",
      "subFieldLabel": "单价",
      "displayMode": "auto_fill",
      "dataSource": "api",
      "dataSourceConfig": {
        "apiUrl": "/api/items/price",
        "method": "GET",
        "params": {
          "itemName": "${item_name}",
          "usage": "${item_usage}"
        }
      }
    }
  ],
  "enabled": true,
  "priority": 1
}
```

## ✅ 功能映射完成度

### **已完成功能** ✅
- [x] 联动应用配置
- [x] 联动条件设置  
- [x] 触发条件判断（等于、不等于、包含等）
- [x] 多条件逻辑组合（AND/OR）
- [x] 选项过滤联动
- [x] 子级数据联动配置
- [x] 联动优先级控制
- [x] 联动启用/禁用

### **联动处理流程** 🔄
1. **条件检查**：`evaluateTriggerConditions()` 验证是否满足触发条件
2. **动作执行**：`processLinkageActions()` 执行配置的联动动作
3. **选项过滤**：`filterOptionsByAction()` 根据规则过滤目标选项
4. **子级联动**：支持API调用获取关联数据

### **支持的操作符** 🎯
- `equals` / `eq`: 等于
- `not_equals` / `ne`: 不等于  
- `contains`: 包含
- `not_contains`: 不包含
- `in`: 在列表中
- `not_in`: 不在列表中

### **支持的联动动作** ⚡
- `filter_options`: 过滤选项（主要功能）
- `set_value`: 设置字段值（前端处理）
- `show_hide`: 显示隐藏（前端处理）
- `enable_disable`: 启用禁用（前端处理）

### **前端集成要点** 💡
1. **实时响应**：字段值改变时触发联动检查
2. **条件判断**：按照triggerConditions配置进行条件评估
3. **动作执行**：根据linkageActions配置执行相应动作
4. **API调用**：subDataLinkages配置的API调用由前端负责
5. **优先级处理**：多个联动规则按priority排序执行

## 🚀 使用方法

### **后端配置**
表单设计时，按照上述JSON结构配置联动规则，存储在表单配置中。

### **前端处理**
1. 监听表格字段值变化
2. 调用 `TableLinkageService.processTableLinkage()` 处理联动
3. 根据返回结果更新目标字段的选项或值
4. 处理子级数据联动的API调用

### **数据存储**
联动配置作为表单配置的一部分存储在 `form_config` JSON字段中，支持动态表结构变更时的联动规则同步更新。

---

**✅ 结论：我们的联动配置完全符合图中界面的功能要求，并提供了更强的扩展性和灵活性！** 