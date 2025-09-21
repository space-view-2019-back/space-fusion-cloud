# 前端处理表格联动的使用说明

## 📋 整体流程

根据最新的架构设计，**表格数据联动完全由前端处理**，后端只负责：
1. 存储联动配置
2. 提供辅助接口
3. 保存最终数据（不处理联动）

## 🔄 具体实现步骤

### **第一步：提交联动配置**

前端配置联动规则并保存到表单配置中：

```json
{
  "tableConfig": {
    "enableLinkage": true,
    "linkageConfigs": [
      {
        "linkageName": "物品用途联动物品名称",
        "sourceColumn": "item_usage",
        "targetColumn": "item_name", 
        "linkageType": "option_filter",
        "triggerConditions": [
          {
            "fieldName": "item_usage",
            "operator": "equals",
            "conditionValue": "office",
            "valueType": "current_field_value"
          }
        ],
        "linkageActions": [
          {
            "actionType": "filter_options",
            "targetField": "item_name",
            "actionParams": {
              "filterRule": {
                "office": ["笔记本", "打印纸", "文具"],
                "it": ["笔记本电脑", "鼠标", "键盘"]
              }
            }
          }
        ]
      }
    ]
  }
}
```

### **第二步：前端实现联动处理**

```javascript
// 前端联动处理示例
class TableLinkageProcessor {
  
  // 处理单行数据的联动
  processRowLinkage(rowData, linkageConfigs) {
    linkageConfigs.forEach(config => {
      const sourceValue = rowData[config.sourceColumn];
      
      // 检查触发条件
      if (this.checkTriggerConditions(config.triggerConditions, sourceValue)) {
        // 执行联动动作
        config.linkageActions.forEach(action => {
          this.executeAction(action, sourceValue, rowData);
        });
      }
    });
  }
  
  // 检查触发条件
  checkTriggerConditions(conditions, sourceValue) {
    return conditions.every(condition => {
      switch(condition.operator) {
        case 'equals': return sourceValue === condition.conditionValue;
        case 'contains': return sourceValue?.toString().includes(condition.conditionValue);
        // ... 其他操作符
        default: return false;
      }
    });
  }
  
  // 执行联动动作
  executeAction(action, sourceValue, rowData) {
    switch(action.actionType) {
      case 'filter_options':
        this.filterTargetOptions(action, sourceValue);
        break;
      case 'set_value':
        rowData[action.targetField] = this.calculateTargetValue(action, sourceValue);
        break;
      // ... 其他动作类型
    }
  }
  
  // 过滤目标选项
  filterTargetOptions(action, sourceValue) {
    const filterRule = action.actionParams.filterRule;
    const validOptions = filterRule[sourceValue] || [];
    
    // 更新UI中的选项列表
    this.updateFieldOptions(action.targetField, validOptions);
  }
}
```

### **第三步：数据提交时不启用后端联动**

```javascript
// 提交数据时设置 enableBackendLinkage = false
const submitData = {
  mainData: {
    // ... 主表数据
  },
  subDataList: {
    "sub_table_1": [
      {
        "item_usage": "office",
        "item_name": "笔记本",  // 前端根据联动配置已处理
        "unit_price": 100
      }
    ]
  },
  operatorId: "user123",
  enableBackendLinkage: false  // 关键：不启用后端联动处理
};

// 调用保存接口
fetch('/dynamic-data/123', {
  method: 'POST',
  body: JSON.stringify(submitData)
});
```

## 🛠️ 辅助接口

### **1. 联动触发处理接口**

如果前端需要服务器端帮助处理复杂的联动逻辑：

```javascript
// POST /dynamic-data/linkage/trigger
const response = await fetch('/dynamic-data/linkage/trigger', {
  method: 'POST',
  body: JSON.stringify({
    linkageConfig: {
      // ... 联动配置
    },
    sourceValue: "office",
    targetOptions: [
      {value: "laptop", label: "笔记本"},
      {value: "paper", label: "打印纸"}
    ]
  })
});

const filteredOptions = await response.json();
```

### **2. 子表表格数据操作接口**

```javascript
// 获取子表中的表格字段数据
// GET /dynamic-data/linkage/{formId}/{mainRecordId}/sub-table/{subTableName}/table-field/{tableFieldName}
const tableData = await fetch(`/dynamic-data/linkage/123/456/sub-table/order_items/table-field/item_details`)
  .then(res => res.json());

// 保存处理后的表格数据
// POST /dynamic-data/linkage/{formId}/{mainRecordId}/sub-table/{subTableName}/table-field/{tableFieldName}
await fetch(`/dynamic-data/linkage/123/456/sub-table/order_items/table-field/item_details`, {
  method: 'POST',
  body: JSON.stringify(processedTableData)
});
```

## ✅ 优势

1. **性能更好**：联动在前端实时处理，无需等待服务器响应
2. **用户体验佳**：即时反馈，无网络延迟
3. **服务器压力小**：后端只负责数据存储，不处理业务逻辑
4. **灵活性强**：前端可以实现复杂的联动逻辑和UI交互

## ⚠️ 注意事项

1. **数据一致性**：前端必须严格按照联动配置处理数据
2. **验证机制**：后端仍需要对提交的数据进行验证
3. **容错处理**：前端应处理联动配置异常的情况
4. **配置管理**：联动配置的变更需要前端重新加载并处理 