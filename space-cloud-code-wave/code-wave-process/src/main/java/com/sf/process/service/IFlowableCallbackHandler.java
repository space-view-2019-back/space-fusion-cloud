package com.sf.process.service;

import com.sf.process.model.enums.ProcessApprovalStatusEnum;

/**
 * Flowable回调处理器接口
 * 用于处理Flowable流程引擎的各种事件回调
 *
 * @author system
 * @since 2025-01-01
 */
public interface IFlowableCallbackHandler {

    /**
     * 流程启动回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     */
    void onProcessStarted(String processInstanceId, String businessKey);

    /**
     * 任务创建回调
     *
     * @param processInstanceId 流程实例ID
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assignee 分配人
     */
    void onTaskCreated(String processInstanceId, String taskId, String taskName, String assignee);

    /**
     * 任务完成回调
     *
     * @param processInstanceId 流程实例ID
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assignee 完成人
     * @param outcome 任务结果
     */
    void onTaskCompleted(String processInstanceId, String taskId, String taskName, String assignee, String outcome);

    /**
     * 流程完成回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     * @param endState 结束状态
     */
    void onProcessCompleted(String processInstanceId, String businessKey, String endState);

    /**
     * 流程取消回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     * @param reason 取消原因
     */
    void onProcessCancelled(String processInstanceId, String businessKey, String reason);

    /**
     * 流程暂停回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     */
    void onProcessSuspended(String processInstanceId, String businessKey);

    /**
     * 流程恢复回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     */
    void onProcessResumed(String processInstanceId, String businessKey);

    /**
     * 流程异常回调
     *
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     * @param errorMessage 错误信息
     * @param exception 异常对象
     */
    void onProcessError(String processInstanceId, String businessKey, String errorMessage, Throwable exception);

    /**
     * 任务超时回调
     *
     * @param processInstanceId 流程实例ID
     * @param taskId 任务ID
     * @param assignee 分配人
     * @param timeoutMinutes 超时分钟数
     */
    void onTaskTimeout(String processInstanceId, String taskId, String assignee, Long timeoutMinutes);

    /**
     * 更新审批状态
     * 根据流程状态更新业务记录状态
     *
     * @param processInstanceId 流程实例ID
     * @param status 新状态
     * @param operatorId 操作人ID
     */
    void updateApprovalStatus(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId);
} 