# SubmitApproval 方法返回类型修改为 CommonResponse

## 📋 修改概述

将 `BProcessApprovalRecordServiceImpl#submitApproval` 方法的返回类型从 `Long` 修改为 `CommonResponse<Long>`，以提供更统一的错误处理和响应格式。

## 🔧 修改内容

### 1. 接口修改

**文件：** `IBProcessApprovalRecordService.java`

```java
// 修改前
Long submitApproval(ProcessApprovalSubmitDTO submitDTO);

// 修改后
CommonResponse<Long> submitApproval(ProcessApprovalSubmitDTO submitDTO);
```

**添加导入：**
```java
import com.sf.core.model.bo.CommonResponse;
```

### 2. 实现类修改

**文件：** `BProcessApprovalRecordServiceImpl.java`

**添加导入：**
```java
import com.sf.core.model.bo.CommonResponse;
```

**方法签名修改：**
```java
// 修改前
public Long submitApproval(ProcessApprovalSubmitDTO submitDTO) {

// 修改后
public CommonResponse<Long> submitApproval(ProcessApprovalSubmitDTO submitDTO) {
```

**返回逻辑修改：**
```java
// 修改前
return record.getId();

// 修改后
return CommonResponse.success(record.getId());
```

**异常处理修改：**
```java
// 修改前
} catch (Exception e) {
    log.error("提交审批流程失败", e);
    throw new RuntimeException("提交审批流程失败: " + e.getMessage(), e);
}

// 修改后
} catch (Exception e) {
    log.error("提交审批流程失败", e);
    return CommonResponse.error("提交审批流程失败: " + e.getMessage());
}
```

### 3. 控制器修改

**文件：** `ProcessApprovalController.java`

**简化调用逻辑：**
```java
// 修改前
@PostMapping("/submit")
@SatPermission(apiDesc = "提交审批流程", satellite = false)
public CommonResponse<Long> submitApproval(@Valid @RequestBody ProcessApprovalSubmitDTO submitDTO) {
    log.info("收到审批提交请求，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());
    
    try {
        submitDTO.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        Long approvalRecordId = approvalRecordService.submitApproval(submitDTO);
        return CommonResponse.success(approvalRecordId);
        
    } catch (Exception e) {
        log.error("提交审批流程失败", e);
        return CommonResponse.error("提交审批流程失败: " + e.getMessage());
    }
}

// 修改后
@PostMapping("/submit")
@SatPermission(apiDesc = "提交审批流程", satellite = false)
public CommonResponse<Long> submitApproval(@Valid @RequestBody ProcessApprovalSubmitDTO submitDTO) {
    log.info("收到审批提交请求，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());
    
    submitDTO.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
    return approvalRecordService.submitApproval(submitDTO);
}
```

## 🎯 修改优势

### 1. 统一的响应格式

- **成功响应：** `CommonResponse.success(data)` 提供统一的成功响应格式
- **错误响应：** `CommonResponse.error(message)` 提供统一的错误响应格式
- **状态码：** 自动包含 HTTP 状态码和业务状态码

### 2. 更好的错误处理

- **不再抛出异常：** 服务层不再抛出 `RuntimeException`，而是返回错误响应
- **错误信息统一：** 所有错误信息都通过 `CommonResponse` 统一格式返回
- **日志记录：** 保持原有的日志记录，便于问题排查

### 3. 简化的控制器逻辑

- **减少重复代码：** 控制器不再需要 try-catch 包装
- **直接返回：** 服务层直接返回 `CommonResponse`，控制器直接返回
- **更清晰的职责：** 控制器专注于参数处理和权限控制

## 🚀 使用示例

### 1. 成功响应

```json
{
  "code": 200,
  "message": "操作成功",
  "data": 1234567890123456789,
  "success": true
}
```

### 2. 错误响应

```json
{
  "code": 500,
  "message": "提交审批流程失败: 未找到对应的流程配置，业务ID：123，业务类型：LOW_CODE_BUSINESS",
  "data": null,
  "success": false
}
```

## 🧪 测试

创建了测试类 `BProcessApprovalRecordServiceSubmitApprovalTest` 来验证：

1. **返回类型正确性：** 验证方法返回 `CommonResponse<Long>` 类型
2. **成功场景：** 验证正常提交时返回成功响应
3. **错误场景：** 验证参数错误时返回错误响应
4. **数据完整性：** 验证返回的数据格式正确

## 📝 注意事项

1. **向后兼容性：** 此修改会破坏现有的调用代码，需要同步更新所有调用方
2. **异常处理：** 服务层不再抛出异常，调用方需要检查 `CommonResponse.isSuccess()`
3. **日志记录：** 保持原有的日志记录级别和内容
4. **事务处理：** 保持原有的 `@Transactional` 注解和事务边界

## 🔄 影响范围

### 直接影响的文件：
- `IBProcessApprovalRecordService.java` - 接口定义
- `BProcessApprovalRecordServiceImpl.java` - 实现类
- `ProcessApprovalController.java` - 控制器

### 可能需要更新的文件：
- 其他直接调用 `submitApproval` 方法的服务类
- 相关的单元测试类
- API 文档和接口说明

## ✅ 验证清单

- [x] 接口定义已更新
- [x] 实现类已更新
- [x] 控制器已更新
- [x] 导入语句已添加
- [x] 异常处理已修改
- [x] 测试类已创建
- [x] 编译无错误
- [x] 文档已更新
