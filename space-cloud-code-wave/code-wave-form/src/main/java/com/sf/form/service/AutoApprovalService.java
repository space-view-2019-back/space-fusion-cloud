package com.sf.form.service;

import com.sf.form.enums.BusNodeApprovalStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用自动审批服务
 * 用于处理钉钉流程中的通用自动审批节点
 * 根据流程变量中的审批类型自动执行通过或拒绝操作
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Slf4j
@Service
public class AutoApprovalService implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        String activityId = execution.getCurrentActivityId();
        
        log.info("执行通用自动审批，流程实例ID：{}，活动ID：{}", processInstanceId, activityId);
        
        try {
            // 获取审批类型
            String approvalType = (String) execution.getVariable("approvalType");
            if (!StringUtils.hasText(approvalType)) {
                log.warn("未找到审批类型变量，默认执行自动通过，流程实例ID：{}", processInstanceId);
                approvalType = "AUTO_AGREE";
            }
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("approvalTime", System.currentTimeMillis());
            
            // 根据审批类型设置不同的结果
            switch (approvalType.toUpperCase()) {
                case "AUTO_AGREE":
                case "AUTO_APPROVE":
                    variables.put("approved", true);
                    variables.put("rejected", false);
                    variables.put("autoApproved", true);
                    variables.put("approvalResult", "APPROVED");
                    variables.put("approvalComment", "系统自动通过");
                    variables.put("busNodeApprovalStatus", BusNodeApprovalStatusEnum.AUTO_APPROVED.getStatus());
                    log.info("执行自动通过审批，流程实例ID：{}", processInstanceId);
                    break;
                    
                case "AUTO_REFUSE":
                case "AUTO_REJECT":
                    variables.put("approved", false);
                    variables.put("rejected", true);
                    variables.put("autoRejected", true);
                    variables.put("approvalResult", "REJECTED");
                    variables.put("approvalComment", "系统自动拒绝");
                    variables.put("busNodeApprovalStatus", BusNodeApprovalStatusEnum.AUTO_REJECTED.getStatus());
                    log.info("执行自动拒绝审批，流程实例ID：{}", processInstanceId);
                    break;
                    
                default:
                    log.warn("未知的审批类型：{}，默认执行自动通过，流程实例ID：{}", approvalType, processInstanceId);
                    variables.put("approved", true);
                    variables.put("rejected", false);
                    variables.put("autoApproved", true);
                    variables.put("approvalResult", "APPROVED");
                    variables.put("approvalComment", "系统自动通过（默认）");
                    variables.put("busNodeApprovalStatus", BusNodeApprovalStatusEnum.AUTO_APPROVED.getStatus());
                    break;
            }
            
            // 设置流程变量
            execution.setVariables(variables);
            
            log.info("通用自动审批执行成功，流程实例ID：{}，活动ID：{}，审批类型：{}", 
                    processInstanceId, activityId, approvalType);
            
        } catch (Exception e) {
            log.error("通用自动审批执行失败，流程实例ID：{}，活动ID：{}", processInstanceId, activityId, e);
            throw new RuntimeException("通用自动审批执行失败: " + e.getMessage(), e);
        }
    }
}
