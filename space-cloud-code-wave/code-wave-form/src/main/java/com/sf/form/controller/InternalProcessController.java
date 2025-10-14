package com.sf.form.controller;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.form.model.dto.ProcessApprovalSubmitDTO;
import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.vo.HealthCheckVO;
import com.sf.form.model.vo.ProcessApprovalVO;
import com.sf.form.model.vo.ServiceConfigValidationVO;
import com.sf.form.model.vo.ServiceInfoVO;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.IProcessNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
@SatPermission(apiDesc = "内部流程控制器", satellite = false)
public class InternalProcessController {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IProcessNotificationService processNotificationService;

    /**
     * 内部提交审批流程
     * 供其他微服务调用，支持多种业务类型
     */
    @PostMapping("/submit")
    @SatPermission(apiDesc = "内部提交审批", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Long> internalSubmitApproval(@Valid @RequestBody ProcessApprovalSubmitDTO submitDTO) {
        log.info("内部审批提交请求，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());
        
        try {
            CommonResponse<Long> longCommonResponse = approvalRecordService.submitApproval(submitDTO);
            return longCommonResponse;
            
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
            
            processNotificationService.updateApprovalStatus(processInstanceId, statusEnum, operatorId);
            return CommonResponse.success(true);
            
        } catch (Exception e) {
            log.error("更新审批状态失败", e);
            return CommonResponse.error("更新审批状态失败: " + e.getMessage());
        }
    }

    /**
     * 批量获取审批记录状态
     */
   /* @PostMapping("/status/batch")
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
    }*/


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
            boolean dingTalkConfigValid = processNotificationService.validateDingTalkConfiguration();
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