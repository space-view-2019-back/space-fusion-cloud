# 逻辑外键环境下的表单删除功能

## 📋 问题背景

在使用逻辑外键（而非物理外键）的数据库设计中，删除表单时无法通过数据库的外键约束自动删除关联的子表。原有的删除逻辑通过查询物理外键来找子表：

```java
// 原有实现 - 无法找到逻辑外键关联的子表
List<Map<String, Object>> foreignKeys = dynamicTableMapper.queryTableForeignKeys(tableName);
boolean isSubTable = foreignKeys.stream()
        .anyMatch(fk -> mainTableName.equals(fk.get("foreign_table_name")));
```

## 🔄 解决方案

### **新的删除流程**

1. **解析表单配置** → 获取所有子表信息
2. **删除表单数据** → 逻辑删除主表和子表数据  
3. **删除表结构** → 物理删除子表和主表
4. **删除元数据** → 逻辑删除表单配置记录

### **关键修改**

#### **1. 从配置获取子表信息**
```java
// 解析表单配置，获取子表信息
DynamicFormConfigDTO formConfig = parseFormConfig(metadata.getFormConfig());

// 遍历子表配置
if (!CollectionUtils.isEmpty(formConfig.getSubTableConfigs())) {
    for (DynamicFormConfigDTO.SubTableConfigDTO subTableConfig : formConfig.getSubTableConfigs()) {
        String subTableName = subTableConfig.getSubTableName();
        // 处理子表删除逻辑
    }
}
```

#### **2. 逻辑删除数据**
```java
// 子表数据逻辑删除
String deleteSql = String.format(
    "UPDATE %s SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0",
    subTableName);
int deletedCount = dynamicDataMapper.updateData(deleteSql);
```

#### **3. 物理删除表结构**
```java
// 删除子表
String dropSql = "DROP TABLE IF EXISTS " + subTableConfig.getSubTableName() + " CASCADE";
dynamicTableService.executeDDL(dropSql);

// 删除主表
dynamicTableService.dropTable(metadata.getMainTableName());
```

## 🚀 实际执行流程

### **调用链路**
```
DynamicFormMetadataController.deleteDynamicForm()
    ↓
DynamicFormMetadataServiceImpl.deleteDynamicForm()
    ↓
1. deleteFormData() - 删除数据
    ↓
2. 删除表结构（子表 + 主表）
    ↓ 
3. removeById() - 删除元数据
```

### **详细步骤**

1. **数据清理阶段**
```java
// 子表数据逻辑删除
UPDATE sub_table_1 SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0;
UPDATE sub_table_2 SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0;

// 主表数据逻辑删除  
UPDATE dyn_form_main_123 SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0;
```

2. **表结构删除阶段**
```sql
-- 删除子表
DROP TABLE IF EXISTS sub_table_1 CASCADE;
DROP TABLE IF EXISTS sub_table_2 CASCADE;

-- 删除主表
DROP TABLE IF EXISTS dyn_form_main_123 CASCADE;
```

3. **元数据清理阶段**
```java
// 逻辑删除表单元数据
UPDATE dynamic_form_metadata SET del_flag = 1 WHERE id = formId;
```

## ✅ 优势特点

### **1. 逻辑外键兼容**
- ✅ 不依赖物理外键约束
- ✅ 从配置中准确获取子表信息
- ✅ 支持复杂的表关联关系

### **2. 安全性保障**
- ✅ 逐步删除，每步都有异常处理
- ✅ 数据删除失败不影响表结构删除
- ✅ 表删除失败不影响元数据清理

### **3. 完整性保证**
- ✅ 删除所有相关的子表数据
- ✅ 删除所有相关的子表结构
- ✅ 清理表单配置元数据

### **4. 操作透明性**
- ✅ 详细的日志记录每个删除步骤
- ✅ 异常信息准确定位问题位置
- ✅ 删除统计信息便于监控

## ⚠️ 注意事项

### **1. 数据安全**
- 删除操作不可逆，请谨慎操作
- 建议删除前进行数据备份
- 重要表单建议先禁用再删除

### **2. 性能考虑**
- 大数据量表的删除可能耗时较长
- 删除过程中会锁表，避免高峰期操作
- 建议在业务低峰期执行删除操作

### **3. 依赖关系**
- 确保没有其他系统依赖要删除的表
- 检查是否有外部程序直接访问表数据
- 验证删除后不会影响其他业务功能

## 📝 使用示例

### **删除表单API调用**
```http
DELETE /dynamic-form/{formId}

响应：
{
  "code": 0,
  "message": "success", 
  "info": true
}
```

### **日志输出示例**
```
2024-01-01 10:00:00 [INFO] 开始删除动态表单: 123
2024-01-01 10:00:01 [INFO] 开始清理表单数据: formId=123, mainTable=dyn_form_main_123
2024-01-01 10:00:01 [INFO] 逻辑删除子表数据: subTable=sub_order_items, deletedCount=25
2024-01-01 10:00:01 [INFO] 逻辑删除子表数据: subTable=sub_attachments, deletedCount=8
2024-01-01 10:00:01 [INFO] 逻辑删除主表数据: mainTable=dyn_form_main_123, deletedCount=156
2024-01-01 10:00:02 [INFO] 成功删除子表: sub_order_items
2024-01-01 10:00:02 [INFO] 成功删除子表: sub_attachments  
2024-01-01 10:00:03 [INFO] 成功删除动态表及子表: dyn_form_main_123
```

## 🎯 总结

此次修改完美解决了逻辑外键环境下的表单删除问题，确保：
- **完整性**：删除所有相关数据和结构
- **安全性**：逐步删除，异常可控
- **透明性**：操作过程完全可追踪
- **兼容性**：适配逻辑外键设计模式 