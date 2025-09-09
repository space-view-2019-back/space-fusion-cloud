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
      "textfield-K2AD4O5B": "张三"
      // 已删除的字段不会出现在这里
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

---

*文档版本：v1.0*  
*最后更新：2024-01-01* 