# 动态表单新功能使用指南

## 📋 新功能概览

根据您的需求，我们为动态表单系统实现了以下7个重要的新功能：

1. **控件级别的逻辑删除** - 支持控件的软删除，物理列保留
2. **插入时校验过滤已删除字段** - 数据校验时忽略已删除的控件
3. **表同步时移除NOT NULL约束** - 由数据校验负责非空校验
4. **控件字段名自动生成** - 后端自动为控件生成唯一字段名
5. **查询时过滤已删除字段元数据** - 前端不接收已删除字段的配置信息
6. **查询时过滤已删除字段数据** - 返回数据中不包含已删除字段的值
7. **插入时从元数据获取默认值** - 默认值不在建表时设置，而在插入时处理
8. **自动注入用户ID** - 插入数据时自动添加当前登录用户ID，实现数据隔离基础
9. **完全禁用物理删除** - 任何字段和子表删除都是逻辑删除，永不执行DROP操作
10. **子表逻辑删除支持** - 子表配置支持逻辑删除，查询和操作时正确过滤

---

## 🚀 功能详细说明

### 1. 控件级别的逻辑删除

#### **变更说明**
- 在 `FormControlConfigDTO` 中新增 `deleted` 字段
- 支持控件的逻辑删除，被删除的控件物理表结构保留

#### **使用示例**
```json
{
  "controlType": "SINGLE_TEXT",
  "label": "身份证号",
  "fieldName": "textfield-12345678",
  "required": false,
  "visible": false,
  "mainTableField": true,
  "deleted": true,    // 标记为已删除
  "defaultValue": "",
  "placeholder": "请输入身份证号"
}
```

#### **影响范围**
- 已删除的控件不参与数据校验
- 已删除的控件数据不在查询结果中返回
- 已删除的控件配置信息不返回给前端

---

### 2. 控件字段名自动生成

#### **变更说明**
- 新增 `FieldNameGenerator` 工具类
- 控件字段名由后端自动生成，格式：`{ControlType}-{8位随机字符}`
- 确保表内唯一性，包括已删除的字段

#### **生成规则**
```java
// 示例生成的字段名
textfield-K2AD4O5B        // 单行文本框
numberfield-X9M3N7Q2      // 数字输入框
radiobutton-L4P8W6R5      // 单选框
datefield-Z1C9V4H8        // 日期选择器
```

#### **使用方法**
```json
{
  "controlType": "SINGLE_TEXT",
  "label": "员工姓名",
  "fieldName": "",          // 留空，后端自动生成
  "required": true,
  "visible": true,
  "mainTableField": true
}
```

#### **API响应**
```json
{
  "controlType": "SINGLE_TEXT",
  "label": "员工姓名", 
  "fieldName": "textfield-K2AD4O5B",  // 后端生成
  "required": true,
  "visible": true,
  "mainTableField": true
}
```

---

### 3. 表同步优化

#### **变更说明**
- 创建和同步表时不再设置 NOT NULL 约束
- 不再在表定义中设置 DEFAULT 值
- 数据校验负责必填字段的验证

#### **建表SQL对比**

**之前：**
```sql
CREATE TABLE dyn_table_123 (
  id BIGINT PRIMARY KEY,
  employee_name VARCHAR(255) NOT NULL,           -- 有NOT NULL约束
  employee_id VARCHAR(50) NOT NULL DEFAULT 'EMP', -- 有默认值
  gender VARCHAR(10) DEFAULT '男',                -- 有默认值
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**现在：**
```sql
CREATE TABLE dyn_table_123 (
  id BIGINT PRIMARY KEY,
  textfield_K2AD4O5B VARCHAR(255),      -- 无NOT NULL约束
  textfield_X9M3N7Q2 VARCHAR(50),       -- 无默认值  
  radiobutton_L4P8W6R5 VARCHAR(10),     -- 无默认值
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

### 4. 数据校验优化

#### **变更说明**
- 校验时自动过滤已删除的字段
- 必填校验由数据校验服务负责，不依赖数据库约束

#### **校验逻辑**
```java
// 获取未删除的主表字段配置
List<FormControlConfigDTO> mainTableControls = formConfig.getControlConfigs().stream()
    .filter(control -> Boolean.TRUE.equals(control.getMainTableField()))
    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除字段
    .collect(Collectors.toList());
```

---

### 5. 默认值处理

#### **变更说明**
- 插入数据时从元数据中读取默认值
- 支持主表和子表的默认值处理
- 空值字段自动填充默认值

#### **处理逻辑**
```java
// 插入数据时处理默认值
Map<String, Object> processedMainData = processDataWithDefaults(
    insertDTO.getMainData(), formConfig, true);
```

#### **示例**
```json
// 控件配置
{
  "fieldName": "textfield-K2AD4O5B",
  "defaultValue": "EMP",
  "label": "员工工号"
}

// 插入数据（用户未填写工号）
{
  "mainData": {
    "textfield-X9M3N7Q2": "张三"  // 只有姓名
  }
}

// 处理后的数据
{
  "mainData": {
    "textfield-X9M3N7Q2": "张三",
    "textfield-K2AD4O5B": "EMP"   // 自动填充默认值
  }
}
```

---

### 6. 查询数据过滤

#### **变更说明**
- 查询结果自动过滤已删除字段的数据
- 主表和子表数据都会被过滤
- 保留系统字段（id、create_time等）

#### **过滤示例**
```java
// 数据库中的原始数据
{
  "id": "123456789",
  "textfield-K2AD4O5B": "张三",      // 有效字段
  "textfield-DELETED01": "410101",   // 已删除字段
  "create_time": "2024-01-01 10:00:00"
}

// 返回给前端的数据（已删除字段被过滤）
{
  "id": "123456789", 
  "textfield-K2AD4O5B": "张三",      // 保留
  "create_time": "2024-01-01 10:00:00"
}
```

### 8. 用户ID自动注入

#### **变更说明**
- 插入主表和子表数据时自动注入当前登录用户ID
- 使用 `SpaceFusionStpUtil.getLoginId()` 获取当前用户ID
- 为数据隔离功能奠定基础

#### **实现原理**
```java
// 主表插入时自动添加用户ID
Long userId = SpaceFusionStpUtil.getLoginId();
if (userId != null) {
    columns.add("user_id");
    values.add(String.valueOf(userId));
}

// 子表插入时同样自动添加用户ID
Long userId = SpaceFusionStpUtil.getLoginId();
if (userId != null) {
    columns.add("user_id");
    values.add(String.valueOf(userId));
}
```

#### **SQL示例**
```sql
-- 主表插入SQL
INSERT INTO dyn_table_123 (id, user_id, create_by, textfield-K2AD4O5B) 
VALUES (123456789, 1001, 'user123', '张三');

-- 子表插入SQL  
INSERT INTO work_experience (id, main_id, user_id, create_by, textarea-X9M3N7Q2) 
VALUES (987654321, 123456789, 1001, 'user123', '负责系统开发');
```

#### **数据隔离基础**
- 每条记录都关联到具体用户
- 为后续查询过滤提供条件
- 支持多租户数据隔离场景

### 9. 完全禁用物理删除

#### **重要升级**
- **完全禁用物理删除**: 任何情况下都不执行DROP COLUMN或DROP TABLE操作
- **终极数据保护**: 所有历史数据和物理结构永久保护
- **零风险操作**: 消除了误删数据的所有可能性

#### **核心原则**
```java
// 新的删除处理逻辑：完全不物理删除
for (FormControlConfigDTO oldControl : oldControls) {
    if (!newFieldMap.containsKey(oldControl.getFieldName())) {
        // ✅ 不再执行物理删除，保留所有历史字段和数据
        log.info("检测到字段从配置中移除，但保留物理结构: {}.{}", tableName, oldControl.getFieldName());
        log.info("历史数据和物理字段得到保护，如需恢复请重新添加到配置中");
        // 完全注释掉物理删除操作
        // dropTableColumn(tableName, oldControl.getFieldName());
    }
}

// 子表删除处理：同样完全不物理删除
for (String oldSubTableName : oldSubTables.keySet()) {
    if (!newSubTables.containsKey(oldSubTableName)) {
        // ✅ 不再执行物理子表删除，保留所有历史子表和数据
        log.info("检测到子表从配置中移除，但保留物理结构: {}", oldSubTableName);
        // 完全注释掉物理删除操作
        // dropSubTable(oldSubTableName);
    }
}
```

#### **三种删除场景的处理**
1. **逻辑删除**: `deleted: true` - 业务过滤，物理保留
2. **配置移除**: 完全从配置中移除 - 仍然物理保留
3. **恢复使用**: 重新添加到配置 - 立即恢复，历史数据完整

#### **保护效果**
```sql
-- 任何删除操作都不会产生这些危险SQL：
-- ❌ DROP COLUMN field_name CASCADE;
-- ❌ DROP TABLE sub_table_name CASCADE;

-- 物理表结构永远保持完整，只有新增操作：
-- ✅ ALTER TABLE main_table ADD COLUMN new_field VARCHAR(255);
-- ✅ CREATE TABLE new_sub_table (...);
```

### 10. 子表逻辑删除支持

#### **变更说明**
- 在`SubTableConfigDTO`中新增`deleted`字段
- 查询时先过滤未删除的子表配置，再关联查询数据
- 插入、删除、默认值处理时都正确过滤已删除子表

#### **技术实现**
```java
// 子表配置扩展
public static class SubTableConfigDTO {
    private String subTableName;
    private String subTableLabel;
    private String relationField;
    private Integer sortOrder;
    private Boolean deleted = false;  // 新增逻辑删除标记
}

// 查询时过滤已删除子表
List<SubTableConfigDTO> activeSubTables = formConfig.getSubTableConfigs().stream()
    .filter(subTableConfig -> !Boolean.TRUE.equals(subTableConfig.getDeleted()))
    .collect(Collectors.toList());
```

#### **业务逻辑优化**
- **querySubTableData**: 只查询未删除的子表数据
- **insertSubTableData**: 只插入未删除的子表数据  
- **deleteSubTableData**: 只删除未删除的子表数据
- **processSubDataWithDefaults**: 只处理未删除子表的默认值

#### **子表删除效果**
- 物理子表结构完整保留
- 历史子表数据完整保存
- 业务逻辑正确过滤已删除子表
- 支持子表恢复（`deleted=false`）

---

## 🔧 API使用说明

### 创建表单

**请求示例：**
```json
POST /api/form/metadata

{
  "formName": "员工信息表单",
  "formDescription": "员工基本信息管理",
  "controlConfigs": [
    {
      "controlType": "SINGLE_TEXT",
      "label": "员工姓名",
      "fieldName": "",                // 留空，自动生成
      "required": true,
      "visible": true,
      "mainTableField": true,
      "deleted": false,
      "defaultValue": ""
    }
  ]
}
```

**响应示例：**
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "formName": "员工信息表单",
    "mainTableName": "dyn_table_1", 
    "formConfig": {
      "controlConfigs": [
                 {
           "controlType": "SINGLE_TEXT",
           "label": "员工姓名",
           "fieldName": "textfield-K2AD4O5B",  // 自动生成
           "required": true,
           "visible": true,
           "mainTableField": true,
           "deleted": false
         }
      ]
    }
  }
}
```

### 插入数据

**请求示例：**
```json
POST /api/form/data/1

{
  "mainData": {
    "textfield-K2AD4O5B": "张三"
    // 其他字段如果有默认值会自动填充
    // user_id会自动注入，无需手动传递
  },
  "operatorId": "user123"
}
```

### 查询数据

**响应示例：**
```json
{
  "code": 200,
  "data": {
    "id": "123456789",
    "mainData": {
      "textfield-K2AD4O5B": "张三",
      "user_id": 1001,
      "create_by": "user123",
      "create_time": "2024-01-01 10:00:00"
      // 已删除的字段不会出现在这里
    },
    "subDataList": {
      "work_experience": [
        {
          "id": "987654321",
          "main_id": 123456789,
          "user_id": 1001,
          "textarea-X9M3N7Q2": "负责系统开发",
          "create_by": "user123",
          "create_time": "2024-01-01 10:00:00"
        }
      ]
    },
    "formName": "员工信息表单"
  }
}
```

---

## ⚠️ 注意事项

### 1. 字段名生成
- 字段名一旦生成就不会改变
- 即使控件被标记删除，字段名仍保持唯一
- 建议不要手动修改生成的字段名

### 2. 逻辑删除
- 删除控件只是标记删除，物理表结构不变
- 已删除字段的历史数据仍然存在
- 恢复控件需要将 `deleted` 设为 `false`

### 3. 默认值处理
- 默认值在每次插入时都会处理
- 如果用户提供了值，则使用用户值
- 空字符串会被识别为空值，会填充默认值

### 4. 数据校验
- 必填校验不再依赖数据库约束
- 数据校验服务会忽略已删除的字段
- 建议在前端也同步控件的删除状态

### 5. 性能考虑
- 字段名生成使用了随机算法，理论上冲突概率极低
- 大量字段时可能需要多次尝试生成唯一名称
- 过滤逻辑在查询时执行，大数据量时注意性能

### 6. 用户ID注入
- 用户ID自动从当前登录会话获取，无需手动传递
- 如果获取不到用户ID，该字段会被跳过
- 建议在user_id字段上建立索引提高查询性能
- 为后续数据隔离功能预留基础设施

### 7. 完全禁用物理删除
- 任何字段和子表删除都不会执行物理删除操作
- 所有历史数据和物理结构得到永久保护
- 支持通过重新添加配置来恢复任何"删除"的字段或子表
- 消除了数据丢失的所有风险

### 8. 子表逻辑删除
- 子表配置支持逻辑删除标记（deleted字段）
- 查询和操作时自动过滤已删除的子表
- 已删除子表的物理结构和历史数据完整保留
- 支持子表的即时恢复和历史数据访问

---

## 🧪 测试用例

### 测试用例1：控件删除和恢复
```json
// 1. 创建表单
// 2. 标记控件删除 (deleted: true)
// 3. 插入数据 (验证已删除字段不校验)
// 4. 查询数据 (验证已删除字段不返回)
// 5. 恢复控件 (deleted: false)
// 6. 查询数据 (验证字段恢复显示)
```

### 测试用例2：字段名唯一性
```json
// 1. 创建多个相同类型控件
// 2. 验证生成的字段名都不同
// 3. 删除一个控件后再新增
// 4. 验证新生成的字段名不与已有的冲突
```

### 测试用例3：默认值处理
```json
// 1. 设置控件默认值
// 2. 插入数据时不传该字段
// 3. 验证插入后该字段值为默认值
// 4. 插入数据时传入空字符串
// 5. 验证该字段被填充为默认值
```

### 测试用例4：用户ID自动注入
```json
// 1. 用户A登录系统（user_id=1001）
// 2. 用户A创建表单数据
// 3. 验证主表和子表都包含user_id=1001
// 4. 用户B登录系统（user_id=1002）
// 5. 用户B创建表单数据
// 6. 验证主表和子表都包含user_id=1002
// 7. 查询数据时验证user_id字段正确返回
```

### 测试用例5：完全禁用物理删除验证
```json
// 1. 创建包含主表字段和多个子表的完整表单
// 2. 插入多条历史数据到主表和各个子表
// 3. 将某些字段标记为逻辑删除(deleted=true)
// 4. 将某个子表标记为逻辑删除(deleted=true)
// 5. 完全从配置中移除其他字段和子表
// 6. 触发表结构同步
// 7. 验证所有物理表和字段完全保留
// 8. 验证历史数据完整无损
// 9. 验证业务逻辑正确过滤已删除项
// 10. 恢复所有删除项并验证功能完全恢复
```

### 测试用例6：子表逻辑删除功能验证
```json
// 1. 创建包含多个子表的表单配置
// 2. 插入数据到所有子表
// 3. 标记部分子表为逻辑删除(deleted=true)
// 4. 验证查询时不返回已删除子表数据
// 5. 验证插入时跳过已删除子表
// 6. 验证物理子表结构完全保留
// 7. 验证子表历史数据完整
// 8. 恢复子表(deleted=false)并验证功能恢复
```

---

## 📞 技术支持

如果您在使用过程中遇到任何问题，请：

1. 查看日志文件中的相关信息
2. 确认配置文件格式正确
3. 验证数据库表结构是否正常
4. 联系技术支持团队

**日志关键字段：**
- `processFieldNames`: 字段名生成
- `processDataWithDefaults`: 默认值处理  
- `filterDeletedFieldData`: 已删除字段过滤
- `validateFormData`: 数据校验
- `insertMainTableData`: 主表数据插入（包含用户ID）
- `insertSingleSubTableData`: 子表数据插入（包含用户ID）
- `compareAndAlterTableFields`: 表结构同步（完全禁用物理删除）
- `syncSubTableStructure`: 子表结构同步（完全禁用物理删除）
- `querySubTableData`: 子表数据查询（过滤已删除子表）
- `insertSubTableData`: 子表数据插入（过滤已删除子表）
- `deleteSubTableData`: 子表数据删除（过滤已删除子表）
- `processSubDataWithDefaults`: 子表默认值处理（过滤已删除子表）

---

*文档版本：v1.3*  
*最后更新：2024-01-01*  
*重要升级：完全禁用物理删除 + 子表逻辑删除支持* 