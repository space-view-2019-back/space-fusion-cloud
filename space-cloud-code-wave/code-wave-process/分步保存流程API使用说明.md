# 分步保存流程API使用说明

## 📋 概述

为了提供更灵活的流程管理体验，我们实现了分步保存流程的功能。用户可以先保存流程的基本信息，然后再保存流程定义数据，最后进行发布。

## 🔧 API接口说明

### 1. 第一步：保存流程基本信息

**接口路径：** `POST /api/process/save/basic`

**功能描述：** 保存流程的基本信息（流程名称、业务ID、业务类型、描述）

**请求参数：**
```json
{
    "busId": 12345,
    "busType": "APPROVAL",
    "processName": "请假审批流程",
    "description": "员工请假审批流程"
}
```

**响应结果：**
```json
{
    "code": 200,
    "message": "操作成功",
    "data": 1234567890123456789
}
```

**说明：**
- `busId`: 业务ID，必须唯一
- `busType`: 业务类型枚举值
- `processName`: 流程名称
- `description`: 流程描述（可选）
- 返回的 `data` 是流程配置ID，用于后续操作

### 2. 第二步：保存流程数据

**接口路径：** `POST /api/process/save/data`

**功能描述：** 保存流程定义数据（钉钉流程JSON）

**请求参数：**
```json
{
    "configId": 1234567890123456789,
    "processJson": {
        "id": "process_001",
        "name": "请假审批流程",
        "nodes": [
            {
                "id": "start",
                "type": "START",
                "name": "开始"
            },
            {
                "id": "approval",
                "type": "APPROVAL",
                "name": "部门审批"
            }
        ]
    }
}
```

**响应结果：**
```json
{
    "code": 200,
    "message": "操作成功",
    "data": true
}
```

**说明：**
- `configId`: 第一步返回的流程配置ID
- `processJson`: 钉钉流程定义JSON
- 系统会自动将钉钉流程转换为BPMN XML

### 3. 发布流程（增强版）

**接口路径：** `POST /api/process/publish/{id}`

**功能描述：** 发布流程到Flowable引擎

**路径参数：**
- `id`: 流程配置ID

**响应结果：**
```json
{
    "code": 200,
    "message": "操作成功",
    "data": true
}
```

**增强功能：**
- 自动检查流程配置是否存在
- 检查是否有流程定义数据
- 只有存在完整流程数据才能发布

**错误情况：**
- 流程配置不存在：返回错误信息
- 缺少流程数据：提示先保存流程定义数据

### 4. 删除流程（增强版）

**接口路径：** `DELETE /api/process/delete/{id}`

**功能描述：** 删除流程配置

**路径参数：**
- `id`: 流程配置ID

**响应结果：**
```json
{
    "code": 200,
    "message": "操作成功",
    "data": true
}
```

**增强功能：**
- 检查流程配置是否存在
- 检查是否有相关流程实例（不仅仅是判断是否发布）
- 如果有相关流程实例，阻止删除操作

**错误情况：**
- 流程配置不存在：返回错误信息
- 存在相关流程实例：提示先处理相关流程实例

## 🔄 完整使用流程

### 场景1：分步创建流程

```bash
# 1. 保存基本信息
curl -X POST /api/process/save/basic \
  -H "Content-Type: application/json" \
  -d '{
    "busId": 12345,
    "busType": "APPROVAL",
    "processName": "请假审批流程",
    "description": "员工请假审批流程"
  }'

# 返回：{"code": 200, "data": 1234567890123456789}

# 2. 保存流程数据
curl -X POST /api/process/save/data \
  -H "Content-Type: application/json" \
  -d '{
    "configId": 1234567890123456789,
    "processJson": {
      "id": "process_001",
      "name": "请假审批流程",
      "nodes": [...]
    }
  }'

# 3. 发布流程
curl -X POST /api/process/publish/1234567890123456789
```

### 场景2：兼容旧版本（一次性保存）

```bash
# 使用原有的save接口，一次性保存所有信息
curl -X POST /api/process/save \
  -H "Content-Type: application/json" \
  -d '{
    "busId": 12345,
    "busType": "APPROVAL",
    "processName": "请假审批流程",
    "description": "员工请假审批流程",
    "processJson": {...}
  }'
```

## ⚠️ 注意事项

1. **分步保存的优势：**
   - 可以先创建流程配置，后续再完善流程定义
   - 支持草稿状态，便于流程设计
   - 减少一次性传输大量数据

2. **发布前检查：**
   - 必须完成两步保存才能发布
   - 系统会自动验证流程数据的完整性

3. **删除前检查：**
   - 不仅检查是否已发布
   - 还会检查是否有相关的流程实例
   - 确保数据安全

4. **兼容性：**
   - 保留原有的 `/api/process/save` 接口
   - 新接口不影响现有功能

## 🔍 错误码说明

| 错误码 | 错误信息 | 解决方案 |
|--------|----------|----------|
| 400 | 业务ID已存在 | 使用不同的业务ID |
| 400 | 流程配置不存在 | 检查配置ID是否正确 |
| 400 | 流程配置缺少流程数据 | 先调用保存流程数据接口 |
| 400 | 存在相关流程实例 | 先处理相关流程实例再删除 |

## 📝 更新日志

- **2025-01-01**: 新增分步保存流程功能
- **2025-01-01**: 增强发布流程的数据验证
- **2025-01-01**: 增强删除流程的实例检查
