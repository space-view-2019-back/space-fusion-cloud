# 动态表单引擎 (Dynamic Form Engine)

基于Spring Boot + MyBatis-Plus + PostgreSQL的动态表单引擎，支持通过拖拽表单控件自动生成数据库表结构和CRUD接口。

## 🚀 核心功能

### 1. 动态表单设计
- **拖拽式设计**：通过前端控件配置自动生成PostgreSQL表结构
- **多种控件支持**：文本框、多选框、日期控件、下拉框等15种控件类型
- **主附表关系**：支持一对多的主表和子表结构设计
- **字段验证**：支持必填、字段长度、数据类型等验证规则

### 2. 自动表结构生成
- **智能映射**：控件类型自动映射到PostgreSQL数据类型
- **约束支持**：支持主键、外键、索引、唯一约束等
- **注释完整**：自动为表和字段添加中文注释
- **事务安全**：表创建过程完全事务化，失败自动回滚

### 3. 表结构同步更新 🆕
- **智能对比**：自动比较新旧表单配置，识别字段变更
- **增量更新**：支持字段新增、删除、类型修改、约束变更
- **完整同步**：数字精度、默认值等所有属性与创建表时处理一致 ✨
- **子表同步**：支持子表的创建、删除和字段同步
- **安全回滚**：表结构更新失败时自动回滚元数据变更
- **数据保护**：字段删除前有充分的数据安全考虑
- **调试友好**：完整的SQL执行日志，便于问题排查

### 4. 元数据管理
- **配置存储**：JSON格式存储表单设计配置
- **版本管理**：支持草稿、发布、禁用等状态管理
- **唯一性校验**：表单名称和表名自动唯一性检查

### 5. 动态数据操作
- **完整CRUD**：支持动态表单数据的增删改查
- **复杂查询**：支持多条件查询、模糊搜索、范围查询
- **分页排序**：完整的分页和多字段排序功能
- **主子表联查**：自动处理主表与子表的关联查询

### 6. 高级控件功能 🆕
- **数字精度控制**：支持自定义整数位数、小数位数、数值范围
- **多选功能**：部门多选、联系人多选，存储为JSON数组
- **文件上传**：图片、附件上传，支持文件类型、大小、数量限制
- **表格控件**：内置表格编辑器，支持多种列类型和数据联动
- **表格联动**：列与列之间的数据联动，动态过滤选项
- **数据验证**：全面的字段级数据验证，包括格式、范围、必填等

### 7. 表格联动系统 🆕
- **联动类型**：支持选项过滤、值变更等多种联动方式
- **联动规则**：基于JSON配置的灵活联动规则定义
- **实时处理**：数据插入和更新时自动处理联动逻辑
- **子表支持**：子表中的表格字段同样支持联动功能

## 🏗️ 系统架构

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   前端表单设计   │───▶│   控件配置JSON   │───▶│  动态表单引擎    │
└─────────────────┘    └─────────────────┘    └─────────────────┘
                                                       │
                                                       ▼
                       ┌─────────────────┐    ┌─────────────────┐
                       │  元数据存储     │◀───│  PostgreSQL表   │
                       │  (Metadata)     │    │  (动态生成)      │
                       └─────────────────┘    └─────────────────┘
```

## 📋 支持的控件类型

| 控件类型（枚举） | 编码 | 说明 | PostgreSQL类型 | 新增功能 |
|-----------|------|------|---------------|----------|
| SINGLE_TEXT | single_text | 单行输入框 | VARCHAR | 长度验证 |
| MULTI_TEXT | multi_text | 多行输入框 | TEXT | 内容长度限制 |
| NUMBER | number | 数字输入框 | NUMERIC(precision,scale) | 🆕 **支持小数精度配置** |
| RADIO | radio | 单选框 | VARCHAR | 选项验证 |
| CHECKBOX | checkbox | 多选框 | TEXT | 多选值验证 |
| DATE | date | 日期选择器 | TIMESTAMP WITH TIME ZONE | 格式验证 |
| DATE_RANGE | date_range | 日期区间 | TEXT | 区间验证 |
| PHONE | phone | 电话号码 | VARCHAR | 手机号格式验证 |
| DESCRIPTION | description | 说明文字 | TEXT | 静态内容 |
| DEPARTMENT | department | 部门单选 | VARCHAR | 单选验证 |
| **DEPARTMENT_MULTI** | department_multi | 🆕 **部门多选** | TEXT | 🆕 **存储Long数组JSON** |
| RESPONSIBLE_PERSON | responsible_person | 负责人 | VARCHAR | 用户验证 |
| CONTACT_PERSON | contact_person | 联系人单选 | VARCHAR | 单选验证 |
| **CONTACT_PERSON_MULTI** | contact_person_multi | 🆕 **联系人多选** | TEXT | 🆕 **存储Long数组JSON** |
| TIME_SWITCH | time_switch | 开关时间 | TEXT | 时间范围配置 |
| **TABLE** | table | 🆕 **表格控件** | TEXT | 🆕 **支持联动、验证** |
| **IMAGE** | image | 🆕 **图片上传** | TEXT | 🆕 **URL数组JSON** |
| **ATTACHMENT** | attachment | 🆕 **附件上传** | TEXT | 🆕 **URL数组JSON** |

## 🔧 技术规范

### 数据类型规范（PostgreSQL优化版）
- **主键ID**: BIGINT 使用hutool雪花ID生成器
- **外键ID**: BIGINT （使用逻辑外键，提升性能）
- **字符串**: VARCHAR(长度可配置)
- **长文本**: TEXT  
- **数字**: NUMERIC(precision,scale) 支持自定义精度
- **日期时间**: TIMESTAMP WITH TIME ZONE（包含时区信息）
- **布尔值**: BOOLEAN（使用true/false，非1/0）
- **文件存储**: TEXT 存储URL数组的JSON格式
- **多选数据**: TEXT 存储ID数组的JSON格式
- **表格数据**: TEXT 存储表格内容的JSON格式
- **逻辑删除**: del_flag INTEGER DEFAULT 0

### PostgreSQL特有优化
- **大小写不敏感查询**: 使用ILIKE替代LIKE
- **标识符规范化**: 表名和字段名统一小写处理
- **时区支持**: 使用TIMESTAMP WITH TIME ZONE存储日期
- **布尔值处理**: 正确处理PostgreSQL的true/false格式
- **SQL注入防护**: 特殊字符转义处理

### 控件类型规范
- **前端传递**: 使用枚举值（如：SINGLE_TEXT、MULTI_TEXT）
- **后端处理**: 自动转换为PostgreSQL数据类型
- **无需指定**: 不再需要前端传递dataType字段，系统自动映射

## 🔧 API 接口

### 表单元数据管理

#### 创建动态表单
```http
POST /dynamic-form
Content-Type: application/json

{
  "formName": "员工信息表",
  "formDescription": "员工基本信息登记",
  "formStatus": 0,
  "controlConfigs": [...],
  "subTableConfigs": [...]
}
```

#### 查询表单列表
```http
GET /dynamic-form?pageNum=1&pageSize=10&formName=员工&formStatus=1
```

#### 查询表单详情
```http
GET /dynamic-form/{id}
```

#### 更新表单配置 ✨**支持表结构同步**
```http
PUT /dynamic-form/{id}
Content-Type: application/json

{
  "formName": "员工信息表(更新)",
  "controlConfigs": [...]
}
```

> **🔥 新功能**: 更新表单配置时自动同步数据库表结构
> - ✅ 自动识别字段变更（新增/删除/修改）
> - ✅ 同步主表和子表结构变化  
> - ✅ 失败时自动回滚元数据变更
> - ⚠️  删除字段会导致数据丢失，请谨慎操作

#### 发布表单
```http
PUT /dynamic-form/{id}/publish
```

#### 删除表单
```http
DELETE /dynamic-form/{id}
```

### 动态数据管理

#### 插入表单数据
```http
POST /dynamic-data/{formId}
Content-Type: application/json

{
  "mainData": {
    "employee_name": "张三",
    "department": "技术部",
    "position": "工程师"
  },
  "subDataList": {
    "employee_work_experience": [
      {
        "company_name": "某公司",
        "job_position": "开发工程师"
      }
    ]
  },
  "operatorId": "user123"
}
```

#### 更新表单数据
```http
PUT /dynamic-data/{formId}/{dataId}
Content-Type: application/json

{
  "mainData": {...},
  "subDataList": {...}
}
```

#### 查询数据详情
```http
GET /dynamic-data/{formId}/{dataId}?includeSubTables=true
```

#### 分页查询数据
```http
POST /dynamic-data/{formId}/page
Content-Type: application/json

{
  "pageNum": 1,
  "pageSize": 10,
  "queryConditions": {
    "department": "技术部"
  },
  "includeSubTables": true,
  "advancedConditions": [
    {
      "fieldName": "employee_name",
      "operator": "LIKE",
      "value": "张"
    }
  ]
}
```

#### 删除数据
```http
DELETE /dynamic-data/{formId}/{dataId}?operatorId=user123
```

#### 批量删除数据
```http
DELETE /dynamic-data/{formId}/batch?dataIds=id1,id2,id3&operatorId=user123
```

#### 统计数据总数
```http
GET /dynamic-data/{formId}/count
```

#### 数据验证
```http
POST /dynamic-data/{formId}/validate
Content-Type: application/json

{
  "mainData": {...}
}
```

#### 高级查询
```http
POST /dynamic-data/{formId}/advanced-query
Content-Type: application/json

{
  "advancedConditions": [
    {
      "fieldName": "base_salary",
      "operator": "BETWEEN",
      "value": 8000,
      "value2": 20000
    }
  ]
}
```

## 📝 配置示例

### 基础控件配置
```json
{
        "controlType": "SINGLE_TEXT",
  "label": "姓名",
  "fieldName": "employee_name",
  "dataType": "varchar",
  "required": true,
  "visible": true,
  "mainTableField": true,
  "fieldLength": 100,
  "placeholder": "请输入姓名",
  "sortOrder": 1
}
```

### 选项控件配置
```json
{
  "controlType": "radio",
  "label": "性别",
  "fieldName": "gender",
  "options": [
    {"value": "male", "label": "男"},
    {"value": "female", "label": "女"}
  ]
}
```

### 日期控件配置
```json
{
  "controlType": "date_range",
  "label": "工作时间",
  "fieldName": "work_period",
  "dateConfig": {
    "format": "yyyy-MM-dd",
    "autoCalculateDuration": true,
    "durationUnit": "day"
  }
}
```

### 子表配置
```json
{
  "subTableConfigs": [
    {
      "subTableName": "employee_work_experience",
      "subTableLabel": "工作经历",
      "relationField": "id",
      "sortOrder": 1
    }
  ]
}
```

## 🎯 表单状态管理

| 状态码 | 状态名称 | 说明 |
|-------|---------|------|
| 0 | 草稿 | 表单设计中，可以修改配置 |
| 1 | 已发布 | 表单已发布，可以填写数据 |
| 2 | 已禁用 | 表单暂时禁用，不可填写 |

## 🔒 字段属性说明

### 通用属性
- **required**: 是否必填
- **visible**: 是否在列表查询中展示
- **mainTableField**: 是否属于主表字段
- **fieldLength**: 字段长度限制
- **defaultValue**: 默认值
- **placeholder**: 占位符提示文本

### 日期属性
- **format**: 日期格式 (yyyy-MM-dd, yyyy-MM-dd HH:mm:ss)
- **autoCalculateDuration**: 是否自动计算时长
- **durationUnit**: 时长单位 (day, hour, minute)

## 🏃‍♂️ 快速开始

### 1. 数据库初始化
执行 `src/main/resources/sql/init_dynamic_form_metadata.sql` 创建元数据表

### 2. 创建表单
```bash
curl -X POST http://localhost:8080/code-wave-form/dynamic-form \
  -H "Content-Type: application/json" \
  -d @src/main/resources/examples/sample_form_config.json
```

### 3. 查看生成的表
表单创建成功后，会自动在数据库中生成对应的数据表：
- 主表：`dyn_form_xxxxxxxx` (自动生成唯一表名)
- 子表：按配置的子表名称创建，如 `employee_work_experience`

### 4. 插入表单数据
```bash
# 假设上一步创建表单返回的ID为 form_123456
curl -X POST http://localhost:8080/code-wave-form/dynamic-data/form_123456 \
  -H "Content-Type: application/json" \
  -d @src/main/resources/examples/sample_data_insert.json
```

### 5. 查询表单数据
```bash
# 分页查询
curl -X POST http://localhost:8080/code-wave-form/dynamic-data/form_123456/page \
  -H "Content-Type: application/json" \
  -d @src/main/resources/examples/sample_data_query.json

# 查询单条数据详情 (假设数据ID为 data_123456)
curl -X GET http://localhost:8080/dynamic-data/form_123456/data_123456
```

### 6. 统计数据
```bash
# 统计总数
curl -X GET http://localhost:8080/code-wave-form/dynamic-data/form_123456/count

# 获取概览信息
curl -X GET http://localhost:8080/code-wave-form/dynamic-data/form_123456/overview
```

## 🔧 技术栈

- **Spring Boot 3.x**: 应用框架
- **MyBatis-Plus**: ORM框架
- **PostgreSQL**: 数据库
- **Jackson**: JSON处理
- **Lombok**: 代码简化

## 📊 数据库表结构

### 元数据表 (dynamic_form_metadata)
```sql
CREATE TABLE dynamic_form_metadata (
    id VARCHAR(32) PRIMARY KEY,
    form_name VARCHAR(255) NOT NULL,
    form_config TEXT NOT NULL,
    main_table_name VARCHAR(255) NOT NULL,
    form_description TEXT,
    form_status INTEGER DEFAULT 0,
    create_by VARCHAR(32),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(32),
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    del_flag INTEGER DEFAULT 0
);
```

### 动态生成的主表结构示例
```sql
CREATE TABLE dyn_form_12345678 (
    id VARCHAR(32) PRIMARY KEY,
    employee_name VARCHAR(100) NOT NULL,
    gender VARCHAR(10) NOT NULL,
    birth_date TIMESTAMP NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(255),
    department VARCHAR(100) NOT NULL,
    position VARCHAR(100) NOT NULL,
    base_salary INTEGER,
    personal_intro TEXT,
    create_by VARCHAR(32),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(32),
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    del_flag INTEGER DEFAULT 0
);
```

### 动态生成的子表结构示例
```sql
CREATE TABLE employee_work_experience (
    id VARCHAR(32) PRIMARY KEY,
    main_id VARCHAR(32) NOT NULL,
    company_name VARCHAR(200) NOT NULL,
    job_position VARCHAR(100) NOT NULL,
    work_period TEXT NOT NULL,
    work_description TEXT,
    create_by VARCHAR(32),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(32),
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    del_flag INTEGER DEFAULT 0,
    CONSTRAINT fk_employee_work_experience_main_id 
    FOREIGN KEY (main_id) REFERENCES dyn_form_12345678(id) ON DELETE CASCADE
);
```

## ⚠️ 注意事项

1. **字段命名规范**: 建议使用下划线命名法，避免使用PostgreSQL保留字
2. **表名唯一性**: 系统会自动生成唯一的主表名，避免冲突
3. **事务处理**: 表创建失败会自动回滚元数据，保证数据一致性
4. **权限控制**: 当前版本不包含权限验证，生产环境请添加相应的权限控制
5. **性能考虑**: 大量动态表时建议定期清理无用的表结构

## 🔍 查询操作符支持

| 操作符 | 说明 | 示例 |
|--------|------|------|
| = | 等于 | `{"fieldName": "name", "operator": "=", "value": "张三"}` |
| != | 不等于 | `{"fieldName": "status", "operator": "!=", "value": "0"}` |
| > | 大于 | `{"fieldName": "salary", "operator": ">", "value": 10000}` |
| < | 小于 | `{"fieldName": "age", "operator": "<", "value": 30}` |
| >= | 大于等于 | `{"fieldName": "salary", "operator": ">=", "value": 8000}` |
| <= | 小于等于 | `{"fieldName": "age", "operator": "<=", "value": 35}` |
| LIKE | 模糊匹配 | `{"fieldName": "name", "operator": "LIKE", "value": "张"}` |
| IN | 包含 | `{"fieldName": "dept", "operator": "IN", "value": ["技术部", "产品部"]}` |
| BETWEEN | 区间 | `{"fieldName": "date", "operator": "BETWEEN", "value": "2024-01-01", "value2": "2024-12-31"}` |

## 📈 功能完成状态

### ✅ 已完成功能
- [x] 动态表单设计和元数据管理
- [x] 自动生成PostgreSQL表结构  
- [x] **表结构同步更新功能（已修复精度和默认值处理）** 🆕
- [x] 动态数据CRUD操作
- [x] 复杂查询条件支持 
- [x] 主表和子表关联操作（逻辑外键）
- [x] 分页查询和统计
- [x] **完整数据验证系统** 🆕
- [x] 批量操作支持
- [x] **数字精度控制** 🆕
- [x] **多选控件支持** 🆕  
- [x] **文件上传控件** 🆕
- [x] **表格控件与联动** 🆕
- [x] **表格数据验证** 🆕

### 🔮 后续计划

- [ ] 表单数据导出功能（Excel/CSV）
- [ ] 表单模板功能
- [ ] 权限控制集成
- [ ] 数据字典管理
- [ ] 表单版本管理
- [ ] 操作日志记录
- [ ] 性能监控和优化

## 📞 技术支持

如有问题，请联系开发团队或提交Issue。 