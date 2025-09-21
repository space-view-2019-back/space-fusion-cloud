# 子表名称自动生成功能实现

## 功能概述

本次更新实现了子表名称的自动生成和存储功能，子表名称由后端自动生成并存储在`dynamic_form_metadata`表的`sub_table_names`字段中，以JSON数组格式存储。

## 主要修改

### 1. 数据库表结构修改

#### 新增字段
- 在`dynamic_form_metadata`表中添加了`sub_table_names`字段（TEXT类型）
- 用于存储子表名称列表，格式为JSON数组，如：`["dyn_sub_1", "dyn_sub_2"]`

#### 相关文件
- `space-cloud-code-wave/code-wave-form/src/main/resources/sql/init_dynamic_form_metadata.sql` - 更新了表结构定义
- `space-cloud-code-wave/code-wave-form/src/main/resources/sql/add_sub_table_names_column.sql` - 数据库迁移脚本

### 2. 实体类修改

#### DynamicFormMetadata实体类
- 添加了`subTableNames`字段
- 使用`@TableField("sub_table_names")`注解映射数据库字段

#### DynamicFormMetadataVO类
- 添加了`subTableNames`字段用于前端展示

### 3. 业务逻辑实现

#### DynamicFormMetadataServiceImpl
- 添加了`generateSubTableNames()`方法：为子表配置自动生成唯一的子表名称
- 添加了`generateUniqueSubTableName()`方法：生成唯一的子表名称（格式：`dyn_sub_` + 8位随机字符串）
- 添加了`generateSubTableNamesJson()`方法：将子表名称列表序列化为JSON数组
- 在`createDynamicForm()`和`updateDynamicForm()`方法中集成了子表名称生成逻辑

#### 子表名称生成规则
- 前缀：`dyn_sub_`
- 后缀：8位随机字符串（UUID去掉连字符后取前8位）
- 确保唯一性：在生成过程中检查已存在的子表名称

### 4. 数据访问层修改

#### DynamicFormMetadataMapper.xml
- 更新了所有查询语句，包含`sub_table_names`字段

## 使用场景

1. **表单创建时**：系统自动为所有子表生成唯一的表名
2. **表单更新时**：重新生成子表名称并更新存储
3. **数据存储**：子表名称以JSON数组格式存储在数据库中
4. **前端展示**：前端可以通过VO获取子表名称列表

## 注意事项

1. 子表名称一旦生成，在表单更新时会保持一致性
2. 子表名称存储在JSON数组中，支持多个子表
3. 子表名称由后端自动生成，前端无需指定
4. 所有查询都会包含`sub_table_names`字段

## 数据库迁移

运行`add_sub_table_names_column.sql`脚本即可为现有系统添加新字段：

```sql
-- 添加字段
ALTER TABLE dynamic_form_metadata 
ADD COLUMN IF NOT EXISTS sub_table_names TEXT;

-- 添加字段注释
COMMENT ON COLUMN dynamic_form_metadata.sub_table_names IS '子表名称列表（JSON数组格式）';

-- 为现有数据设置默认值
UPDATE dynamic_form_metadata 
SET sub_table_names = '[]' 
WHERE sub_table_names IS NULL;
```

## 功能特点

- **自动生成**：子表名称由后端自动生成，无需前端指定
- **唯一性保证**：生成过程中检查已存在的子表名称，确保唯一性
- **JSON存储**：子表名称以JSON数组格式存储在数据库中
- **完整集成**：在表单创建和更新时自动生成并存储子表名称
