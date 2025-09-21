package com.sf.process.service;

import com.sf.process.model.enums.ProcessApprovalStatusEnum;

/**
 * 流程通知服务接口
 * 统一处理流程状态更新和钉钉配置验证
 *
 * @author system
 * @since 2025-01-01
 */
public interface IProcessNotificationService {

    /**
     * 更新审批状态
     * 根据流程状态更新业务记录状态
     *
     * @param processInstanceId 流程实例ID
     * @param status 新状态
     * @param operatorId 操作人ID
     */
    void updateApprovalStatus(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId);

    /**
     * 验证钉钉配置
     * 验证钉钉相关配置是否正确
     *
     * @return 验证结果
     */
    boolean validateDingTalkConfiguration();
}
