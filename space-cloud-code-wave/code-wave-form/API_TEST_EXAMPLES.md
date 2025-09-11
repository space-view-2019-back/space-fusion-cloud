# 子表名称相关API测试示例

## 1. 检查子表名称是否存在

### 请求
```http
GET /dynamic-form/check-sub-table-name?subTableName=dyn_sub_12345678
```

### 响应
```json
{
    "code": 200,
    "message": "操作成功",
    "data": false
}
```

## 2. 生成新的子表名称

### 请求
```http
GET /dynamic-form/generate-sub-table-name
```

### 响应
```json
{
    "code": 200,
    "message": "操作成功",
    "data": "dyn_sub_a1b2c3d4"
}
```

## 使用场景

### 前端添加子表时的流程

1. **生成子表名称**：调用 `/dynamic-form/generate-sub-table-name` 获取一个新的子表名称
2. **验证子表名称**：调用 `/dynamic-form/check-sub-table-name` 验证子表名称是否已被使用
3. **创建子表配置**：使用生成的子表名称创建子表配置
4. **保存表单**：调用创建或更新表单接口保存配置

### 示例代码

```javascript
// 生成新的子表名称
async function generateSubTableName() {
    const response = await fetch('/dynamic-form/generate-sub-table-name');
    const result = await response.json();
    return result.data; // 返回新的子表名称
}

// 检查子表名称是否存在
async function checkSubTableNameExists(subTableName) {
    const response = await fetch(`/dynamic-form/check-sub-table-name?subTableName=${subTableName}`);
    const result = await response.json();
    return result.data; // 返回 true/false
}

// 添加子表的完整流程
async function addSubTable() {
    // 1. 生成新的子表名称
    const subTableName = await generateSubTableName();
    
    // 2. 验证名称是否可用（可选，因为生成时已经确保唯一性）
    const exists = await checkSubTableNameExists(subTableName);
    if (exists) {
        console.warn('子表名称已存在，重新生成');
        return addSubTable(); // 递归重新生成
    }
    
    // 3. 使用生成的子表名称创建子表配置
    const subTableConfig = {
        subTableName: subTableName,
        subTableLabel: '新子表',
        relationField: 'main_id',
        sortOrder: 1,
        // ... 其他配置
    };
    
    return subTableConfig;
}
```

## 注意事项

1. **唯一性保证**：生成的子表名称确保在数据库中唯一
2. **格式规范**：子表名称格式为 `dyn_sub_` + 8位随机字符串
3. **性能考虑**：检查子表名称存在性使用数据库查询，建议缓存结果
4. **错误处理**：所有接口都包含完整的异常处理和错误信息返回
