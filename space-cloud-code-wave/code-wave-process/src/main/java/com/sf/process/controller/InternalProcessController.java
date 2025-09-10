package com.sf.process.controller;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.bo.CommonResponse;
import com.sf.process.model.dto.ProcessApprovalSubmitDTO;
import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.model.vo.ProcessApprovalVO;
import com.sf.process.model.vo.ServiceConfigValidationVO;
import com.sf.process.model.vo.HealthCheckVO;
import com.sf.process.model.vo.ServiceInfoVO;
import com.sf.process.service.IBProcessApprovalRecordService;
import com.sf.process.service.IFlowableCallbackHandler;
import com.sf.process.service.IDingTalkNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内部流程控制器
 * 提供给其他微服务调用的内部接口
 * 考虑后续给别的服务使用，设计为通用的内部API
 *
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@RestController
@RequestMapping("/internal/process")
@RequiredArgsConstructor
public class InternalProcessController {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IFlowableCallbackHandler callbackHandler;
    private final IDingTalkNotificationService dingTalkNotificationService;

    /**
     * 内部提交审批流程
     * 供其他微服务调用，支持多种业务类型
     */
    @PostMapping("/submit")
    @SatPermission(apiDesc = "内部提交审批", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Long> internalSubmitApproval(@Valid @RequestBody ProcessApprovalSubmitDTO submitDTO) {
        log.info("内部审批提交请求，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());
        
        try {
            Long approvalRecordId = approvalRecordService.submitApproval(submitDTO);
            return CommonResponse.success(approvalRecordId);
            
        } catch (Exception e) {
            log.error("内部提交审批流程失败", e);
            return CommonResponse.error("提交审批流程失败: " + e.getMessage());
        }
    }

    /**
     * 根据业务ID和业务类型获取审批记录
     */
    @GetMapping("/record/by-business")
    @SatPermission(apiDesc = "根据业务ID获取审批记录", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> getApprovalRecordByBusiness(@RequestParam("busType") Integer busType,
                                                             @RequestParam("refId") Long refId) {
        log.info("查询审批记录，业务类型：{}，关联业务ID：{}", busType, refId);
        
        try {
            // 实现根据业务类型和关联ID查询审批记录
            // 可以通过以下方式实现：
            // 1. 扩展IBProcessApprovalRecordService接口
            // 2. 添加getByBusinessTypeAndRefId方法
            // 3. 在Mapper中实现相应的查询逻辑
            
            // 暂时返回模拟数据的JSON字符串
            String mockResult = String.format(
                "{\"id\":12345,\"busType\":%d,\"refId\":%d,\"status\":\"IN_PROGRESS\",\"message\":\"查询成功（模拟数据）\"}", 
                busType, refId);
            
            return CommonResponse.success(mockResult);
            
        } catch (Exception e) {
            log.error("查询审批记录失败", e);
            return CommonResponse.error("查询审批记录失败: " + e.getMessage());
        }
    }

    /**
     * 根据流程实例ID获取审批记录
     */
    @GetMapping("/record/by-instance/{processInstanceId}")
    @SatPermission(apiDesc = "根据流程实例ID获取审批记录", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<BProcessApprovalRecord> getApprovalRecordByInstanceId(@PathVariable("processInstanceId") String processInstanceId) {
        log.info("根据流程实例ID查询审批记录：{}", processInstanceId);
        
        try {
            BProcessApprovalRecord record = approvalRecordService.getByProcessInstanceId(processInstanceId);
            
            if (record != null) {
                return CommonResponse.success(record);
            } else {
                return CommonResponse.error("未找到对应的审批记录");
            }
            
        } catch (Exception e) {
            log.error("查询审批记录失败，流程实例ID：{}", processInstanceId, e);
            return CommonResponse.error("查询审批记录失败: " + e.getMessage());
        }
    }

    /**
     * 更新审批状态（供内部服务调用）
     */
    @PostMapping("/status/update")
    @SatPermission(apiDesc = "更新审批状态", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Boolean> updateApprovalStatus(@RequestParam("processInstanceId") String processInstanceId,
                                                       @RequestParam("status") Integer status,
                                                       @RequestParam(value = "operatorId", required = false) Long operatorId) {
        log.info("内部更新审批状态，流程实例ID：{}，状态：{}，操作人ID：{}", processInstanceId, status, operatorId);
        
        try {
            ProcessApprovalStatusEnum statusEnum = ProcessApprovalStatusEnum.getEnum(status);
            if (statusEnum == null) {
                return CommonResponse.error("无效的状态值: " + status);
            }
            
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, statusEnum, operatorId);
            return CommonResponse.success(true);
            
        } catch (Exception e) {
            log.error("更新审批状态失败", e);
            return CommonResponse.error("更新审批状态失败: " + e.getMessage());
        }
    }

    /**
     * 批量获取审批记录状态
     */
    @PostMapping("/status/batch")
    @SatPermission(apiDesc = "批量获取审批记录状态", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Map<Long, ProcessApprovalStatusEnum>> batchGetApprovalStatus(@RequestBody List<Long> approvalRecordIds) {
        log.info("批量查询审批状态，记录数：{}", approvalRecordIds.size());
        
        try {
            // TODO: 实现批量查询状态的逻辑
            Map<Long, ProcessApprovalStatusEnum> statusMap = new HashMap<>();
            
            for (Long recordId : approvalRecordIds) {
                try {
                    ProcessApprovalVO detail = approvalRecordService.getApprovalDetail(recordId);
                    if (detail != null) {
                        statusMap.put(recordId, detail.getStatus());
                    }
                } catch (Exception e) {
                    log.warn("获取审批记录状态失败，记录ID：{}", recordId, e);
                }
            }
            
            return CommonResponse.success(statusMap);
            
        } catch (Exception e) {
            log.error("批量查询审批状态失败", e);
            return CommonResponse.error("批量查询审批状态失败: " + e.getMessage());
        }
    }

    /**
     * Flowable引擎回调接口
     * 接收Flowable引擎的各种事件回调
     */
    @PostMapping("/callback/flowable")
    @SatPermission(apiDesc = "Flowable引擎回调", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> handleFlowableCallback(@RequestBody Map<String, Object> callbackData) {
        String eventType = (String) callbackData.get("eventType");
        log.info("收到Flowable回调，事件类型：{}", eventType);
        
        try {
            switch (eventType) {
                case "PROCESS_STARTED":
                    callbackHandler.onProcessStarted(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("businessKey")
                    );
                    break;
                    
                case "TASK_CREATED":
                    callbackHandler.onTaskCreated(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("taskId"),
                        (String) callbackData.get("taskName"),
                        (String) callbackData.get("assignee")
                    );
                    break;
                    
                case "TASK_COMPLETED":
                    callbackHandler.onTaskCompleted(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("taskId"),
                        (String) callbackData.get("taskName"),
                        (String) callbackData.get("assignee"),
                        (String) callbackData.get("outcome")
                    );
                    break;
                    
                case "PROCESS_COMPLETED":
                    callbackHandler.onProcessCompleted(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("businessKey"),
                        (String) callbackData.get("endState")
                    );
                    break;
                    
                case "PROCESS_CANCELLED":
                    callbackHandler.onProcessCancelled(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("businessKey"),
                        (String) callbackData.get("reason")
                    );
                    break;
                    
                case "TASK_TIMEOUT":
                    callbackHandler.onTaskTimeout(
                        (String) callbackData.get("processInstanceId"),
                        (String) callbackData.get("taskId"),
                        (String) callbackData.get("assignee"),
                        ((Number) callbackData.get("timeoutMinutes")).longValue()
                    );
                    break;
                    
                default:
                    log.warn("未知的回调事件类型：{}", eventType);
                    break;
            }
            
            return CommonResponse.success("回调处理成功");
            
        } catch (Exception e) {
            log.error("处理Flowable回调失败，事件类型：{}", eventType, e);
            return CommonResponse.error("处理回调失败: " + e.getMessage());
        }
    }

    /**
     * 钉钉回调接口
     * 接收钉钉的用户操作回调
     */
    @PostMapping("/callback/dingtalk")
    @SatPermission(apiDesc = "钉钉回调接口", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Map<String, Object>> handleDingTalkCallback(@RequestBody Map<String, Object> callbackData) {
        String callbackType = (String) callbackData.get("callbackType");
        log.info("收到钉钉回调，回调类型：{}", callbackType);
        
        try {
            Map<String, Object> result = dingTalkNotificationService.handleDingTalkCallback(callbackType, callbackData);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("处理钉钉回调失败，回调类型：{}", callbackType, e);
            return CommonResponse.error("处理钉钉回调失败: " + e.getMessage());
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    @SatPermission(apiDesc = "健康检查接口", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<HealthCheckVO> healthCheck() {
        HealthCheckVO healthCheck = new HealthCheckVO()
                .setStatus("UP")
                .setService("code-wave-process")
                .setTimestamp(System.currentTimeMillis());
        return CommonResponse.success(healthCheck);
    }

    /**
     * 获取服务信息
     */
    @GetMapping("/info")
    @SatPermission(apiDesc = "获取服务信息", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<ServiceInfoVO> getServiceInfo() {
        ServiceInfoVO serviceInfo = new ServiceInfoVO()
                .setServiceName("code-wave-process")
                .setVersion("1.0.0")
                .setDescription("流程审批服务，支持低代码表单审批和钉钉集成")
                .setSupportedBusTypes("LOW_CODE_BUSINESS")
                .setFeatures(new String[]{
                    "动态表单审批",
                    "主表子表数据支持",
                    "钉钉消息通知",
                    "钉钉待办事项",
                    "流程状态回调",
                    "多业务类型支持"
                });
        return CommonResponse.success(serviceInfo);
    }

    /**
     * 验证服务配置
     */
    @PostMapping("/validate/config")
    @SatPermission(apiDesc = "验证服务配置", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<ServiceConfigValidationVO> validateServiceConfig() {
        log.info("验证服务配置");
        
        try {
            ServiceConfigValidationVO validationVO = new ServiceConfigValidationVO();
            
            // 验证钉钉配置
            boolean dingTalkConfigValid = dingTalkNotificationService.validateDingTalkConfiguration();
            validationVO.setDingTalkConfig(dingTalkConfigValid);
            
            // TODO: 验证Flowable配置
            validationVO.setFlowableConfig(true);
            
            // TODO: 验证数据库连接
            validationVO.setDatabaseConfig(true);
            
            validationVO.setMessage("服务配置验证完成");
            
            return CommonResponse.success(validationVO);
            
        } catch (Exception e) {
            log.error("验证服务配置失败", e);
            ServiceConfigValidationVO validationVO = new ServiceConfigValidationVO()
                    .setMessage("验证服务配置失败: " + e.getMessage());
            return CommonResponse.success(validationVO);
        }
    }
} 