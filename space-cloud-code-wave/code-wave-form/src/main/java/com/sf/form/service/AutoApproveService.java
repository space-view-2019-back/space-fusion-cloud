package com.sf.form.service;

import com.sf.form.enums.BusNodeApprovalStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 自动通过审批服务
 * 用于处理钉钉流程中的自动通过审批节点
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Slf4j
@Service
public class AutoApproveService implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        String activityId = execution.getCurrentActivityId();
        
        log.info("执行自动通过审批，流程实例ID：{}，活动ID：{}", processInstanceId, activityId);
        
        try {
            // 设置审批结果变量
            Map<String, Object> variables = new HashMap<>();
            variables.put("approved", true);
            variables.put("rejected", false);
            variables.put("autoApproved", true);
            variables.put("approvalResult", "APPROVED");
            variables.put("approvalComment", "系统自动通过");
            variables.put("approvalTime", System.currentTimeMillis());
            variables.put("busNodeApprovalStatus", BusNodeApprovalStatusEnum.AUTO_APPROVED.getStatus());
            
            // 设置流程变量
            execution.setVariables(variables);
            
            log.info("自动通过审批执行成功，流程实例ID：{}，活动ID：{}", processInstanceId, activityId);
            
        } catch (Exception e) {
            log.error("自动通过审批执行失败，流程实例ID：{}，活动ID：{}", processInstanceId, activityId, e);
            throw new RuntimeException("自动通过审批执行失败: " + e.getMessage(), e);
        }
    }
}
