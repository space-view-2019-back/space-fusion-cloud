package com.sf.process.service.impl;

import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.service.IBProcessApprovalRecordService;
import com.sf.process.service.IProcessNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 流程通知服务实现类
 * 统一处理流程状态更新和钉钉配置验证
 *
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessNotificationServiceImpl implements IProcessNotificationService {

    private final IBProcessApprovalRecordService approvalRecordService;

    @Override
    public void updateApprovalStatus(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId) {
        log.info("更新审批状态，流程实例ID：{}，新状态：{}，操作人ID：{}", 
                processInstanceId, status, operatorId);
        
        try {
            // 调用业务服务更新审批记录状态
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, status, operatorId);
            
        } catch (Exception e) {
            log.error("更新审批状态失败，流程实例ID：{}，状态：{}", processInstanceId, status, e);
            throw new RuntimeException("更新审批状态失败", e);
        }
    }

    @Override
    public boolean validateDingTalkConfiguration() {
        log.info("验证钉钉配置");
        
        // TODO: 实现钉钉配置验证逻辑
        // 1. 检查必要的配置参数
        // 2. 验证API密钥有效性
        // 3. 测试连接性
        
        return true;
    }
}
