# 流程版本管理系统 API 使用说明

## 概述

流程版本管理系统提供了完整的流程定义和版本管理功能，支持：
- 流程定义的创建和管理
- 流程版本的创建、更新、发布
- 版本历史记录和查询
- 草稿和发布状态管理

## API 接口列表

### 1. 流程定义管理

#### 1.1 创建流程定义
**接口地址：** `POST /process/version/definition/create`

**请求参数：**
```json
{
  "busId": 12345,
  "busType": "LOW_CODE_BUSINESS",
  "processName": "测试流程",
  "description": "流程描述"
}
```

**响应示例：**
```json
{
  "status": true,
  "code": "OK",
  "msg": null,
  "info": 1234567890
}
```

#### 1.2 查询流程定义列表
**接口地址：** `POST /process/version/definition/query`

**请求参数：**
```json
{
  "busId": 12345,
  "busType": 0,
  "pageNum": 1,
  "pageSize": 10
}
```

#### 1.3 获取流程定义详情
**接口地址：** `POST /process/version/definition/detail`

**请求参数：** `id=1234567890`

#### 1.4 获取流程定义的所有版本
**接口地址：** `POST /process/version/definition/versions`

**请求参数：** `processDefinitionId=1234567890`

#### 1.5 获取最新已发布版本
**接口地址：** `POST /process/version/definition/latest-published`

**请求参数：** `processDefinitionId=1234567890`

### 2. 流程版本管理

#### 2.1 创建流程版本
**接口地址：** `POST /process/version/create`

**请求参数：**
```json
{
  "processDefinitionId": 1234567890,
  "processJson": {
    "type": "START",
    "name": "开始节点",
    "nodeId": "start_1",
    "properties": {}
  },
  "published": false
}
```

**说明：**
- `published: false` 保存为草稿
- `published: true` 直接发布
- 版本名称自动生成：流程版本V1、流程版本V2...

#### 2.2 更新流程版本（仅限草稿）
**接口地址：** `POST /process/version/update`

**请求参数：**
```json
{
  "versionId": 1234567891,
  "processJson": {
    "type": "START",
    "name": "更新后的开始节点",
    "nodeId": "start_1",
    "properties": {}
  }
}
```

#### 2.3 发布流程版本
**接口地址：** `POST /process/version/publish`

**请求参数：** `versionId=1234567891`

#### 2.4 查询流程版本列表
**接口地址：** `POST /process/version/query`

**请求参数：**
```json
{
  "processDefinitionId": 1234567890,
  "published": true,
  "isLatest": true,
  "pageNum": 1,
  "pageSize": 10
}
```

#### 2.5 获取流程版本详情
**接口地址：** `POST /process/version/detail`

**请求参数：** `versionId=1234567891`

#### 2.6 获取最新版本
**接口地址：** `POST /process/version/latest`

**请求参数：** `processDefinitionId=1234567890`

#### 2.7 根据业务获取最新已发布版本
**接口地址：** `POST /process/version/latest-published-by-business`

**请求参数：** `busId=12345&busType=0`

#### 2.8 删除流程版本（仅限草稿）
**接口地址：** `POST /process/version/delete`

**请求参数：** `versionId=1234567891`

## 使用流程

### 1. 创建流程定义
```bash
curl -X POST "http://localhost:8080/process/version/definition/create" \
  -H "Content-Type: application/json" \
  -d '{
    "busId": 12345,
    "busType": "LOW_CODE_BUSINESS",
    "processName": "测试流程",
    "description": "流程描述"
  }'
```

### 2. 创建流程版本（草稿）
```bash
curl -X POST "http://localhost:8080/process/version/create" \
  -H "Content-Type: application/json" \
  -d '{
    "processDefinitionId": 1234567890,
    "processJson": {
      "type": "START",
      "name": "开始节点",
      "nodeId": "start_1",
      "properties": {}
    },
    "published": false
  }'
```

### 3. 发布流程版本
```bash
curl -X POST "http://localhost:8080/process/version/publish?versionId=1234567891"
```

### 4. 查询流程版本列表
```bash
curl -X POST "http://localhost:8080/process/version/query" \
  -H "Content-Type: application/json" \
  -d '{
    "processDefinitionId": 1234567890,
    "pageNum": 1,
    "pageSize": 10
  }'
```

## 数据模型

### 流程定义表 (b_process_definition)
- `id`: 主键ID
- `bus_id`: 业务ID
- `bus_type`: 业务类型
- `create_by`: 创建人
- `create_at`: 创建时间
- `update_at`: 更新时间
- `update_by`: 更新人
- `is_active`: 是否激活

### 流程版本表 (b_process_version)
- `id`: 主键ID
- `process_definition_id`: 流程定义ID
- `version`: 版本号
- `version_name`: 版本名称
- `process_json`: 流程配置JSON
- `converted_xml`: 转换后的BPMN XML
- `published`: 是否已发布
- `deployment_id`: Flowable部署ID
- `is_latest`: 是否最新版本
- `create_by`: 创建人
- `create_at`: 创建时间
- `update_at`: 更新时间
- `update_by`: 更新人

## 注意事项

1. **业务唯一性**：每个 `bus_id + bus_type` 组合只能有一个流程定义
2. **版本管理**：版本号自动递增，版本名称自动生成
3. **状态控制**：只有草稿版本可以修改和删除，已发布版本不可修改
4. **最新版本**：每次创建新版本时，会自动将新版本标记为最新版本
5. **BPMN转换**：系统会自动将钉钉流程JSON转换为BPMN XML
6. **事务管理**：所有操作都在事务中执行，确保数据一致性

## 错误处理

系统使用 `CommonResponse` 统一返回格式：
- `status: true` 表示成功
- `status: false` 表示失败
- `msg` 字段包含错误信息
- `info` 字段包含返回数据

常见错误：
- 业务已存在流程定义
- 流程定义不存在
- 版本不存在
- 已发布版本不允许修改
- 流程转换失败
