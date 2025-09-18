# 钉钉条件转换器功能演示

## 概述

已成功优化 `DingTalkConditionConverter` 类，支持以下新的条件类型：

1. **dingtalk_actioner_range_condition** - 数值范围条件
2. **dingtalk_table_condition** - 表格字段条件  
3. **dingtalk_actioner_dept_condition** - 发起人条件（已优化）

## 支持的条件类型

### 1. 数值范围条件 (dingtalk_actioner_range_condition)

支持所有比较操作符：
- `lt` - 小于
- `le` - 小于等于  
- `e` - 等于
- `ge` - 大于等于
- `gt` - 大于
- `between` - 介于两个数之间

**示例转换结果：**
```java
// 等于条件
"boundEqual": "1", "key": "e" 
→ "${execution.getVariable('NumberField_GBSF9O56AYG0') == 1}"

// 小于等于条件  
"upperBoundEqual": "1", "key": "le"
→ "${execution.getVariable('NumberField_GBSF9O56AYG0') <= 1}"

// 介于条件
"lowerBound": "1", "upperBound": "2", "key": "between"
→ "${execution.getVariable('NumberField_GBSF9O56AYG0') >= 1 && execution.getVariable('NumberField_GBSF9O56AYG0') <= 2}"
```

### 2. 表格条件 (dingtalk_table_condition)

支持表格字段的条件判断：
- `LISTCONTAIN` - 包含指定值
- `LISTCONTAINNEQ` - 不包含指定值

**示例转换结果：**
```java
// 包含条件
"opType": "LISTCONTAIN", "opValue": ["option_0"]
→ "${execution.getVariable('DDSelectField_11ZAYL3HEWEO0') != null && execution.getVariable('DDSelectField_11ZAYL3HEWEO0').containsAny('option_0')}"

// 不包含条件
"opType": "LISTCONTAINNEQ", "opValue": ["option_0"] 
→ "${execution.getVariable('DDSelectField_11ZAYL3HEWEO0') == null || !execution.getVariable('DDSelectField_11ZAYL3HEWEO0').containsAny('option_0')}"
```

### 3. 发起人条件 (dingtalk_actioner_dept_condition)

支持发起人相关的条件判断：
- `user` - 发起人用户ID匹配
- `dept` - 发起人部门ID匹配

**示例转换结果：**
```java
// 发起人用户条件
"type": "user", "value": "012366631420944375"
→ "${initiator == '012366631420944375'}"

// 发起人部门条件
"type": "dept", "value": "dept123"
→ "${initiatorDept == 'dept123'}"
```

## 复杂条件组合

支持条件组之间的OR关系，条件组内条件的AND关系：

**示例：两个条件组**
```java
// 条件组1: xxx <= 1 且 表格不包含选项1
// 条件组2: xxx < 222 且 表格包含选项2 且 发起人是王欢

→ "${(execution.getVariable('NumberField_GBSF9O56AYG0') <= 1 && (execution.getVariable('DDSelectField_11ZAYL3HEWEO0') == null || !execution.getVariable('DDSelectField_11ZAYL3HEWEO0').containsAny('option_0'))) || (execution.getVariable('NumberField_GBSF9O56AYG0') < 222 && (execution.getVariable('DDSelectField_11ZAYL3HEWEO0') != null && execution.getVariable('DDSelectField_11ZAYL3HEWEO0').containsAny('option_1')) && initiator == '012366631420944375')}"
```

## 主要改进

1. **新增条件类型支持**：完整支持钉钉流程中的所有条件类型
2. **操作符映射**：准确映射钉钉条件操作符到Flowable表达式
3. **表格字段处理**：特殊处理表格字段的条件判断逻辑
4. **发起人条件优化**：改进发起人条件的转换逻辑
5. **错误处理**：增强错误处理和日志记录
6. **代码质量**：修复所有编译警告，提高代码可读性

## 使用方式

```java
@Autowired
private DingTalkConditionConverter conditionConverter;

// 转换条件
String expression = conditionConverter.convertConditions(conditions);

// 获取条件描述（用于调试）
String description = conditionConverter.getConditionDescription(conditions);
```

## 测试覆盖

已创建完整的单元测试，覆盖：
- 各种数值范围条件
- 表格包含/不包含条件  
- 发起人用户/部门条件
- 复杂条件组合
- 边界情况处理

所有测试用例都验证了条件转换的正确性和表达式格式的准确性。
