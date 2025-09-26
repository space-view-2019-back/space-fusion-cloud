package com.sf.process.service;

import com.sf.process.model.entity.BProcessApprovalRecord;

import java.util.List;
import java.util.Map;

/**
 * 流程通知生产者服务接口
 * 负责发送流程相关的钉钉通知和待办消息
 * 
 * @author system
 * @since 2025-01-01
 */
public interface IProcessNotificationProducer {

    /**
     * 发送任务创建通知
     * 
     * @param approvalRecord 审批记录
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assigneeId 分配人ID
     */
    void sendTaskCreatedNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId);

    /**
     * 发送任务完成通知
     * 
     * @param approvalRecord 审批记录
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assigneeId 完成人ID
     * @param result 任务结果
     */
    void sendTaskCompletedNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, String result);

    /**
     * 发送任务分配变更通知
     * 
     * @param approvalRecord 审批记录
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param newAssigneeId 新分配人ID
     * @param oldAssigneeId 原分配人ID
     */
    void sendTaskAssignmentNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long newAssigneeId, Long oldAssigneeId);

    /**
     * 发送流程启动通知
     * 
     * @param approvalRecord 审批记录
     */
    void sendProcessStartedNotification(BProcessApprovalRecord approvalRecord);

    /**
     * 发送流程完成通知
     * 
     * @param approvalRecord 审批记录
     * @param finalStatus 最终状态
     */
    void sendProcessCompletedNotification(BProcessApprovalRecord approvalRecord, String finalStatus);

    /**
     * 发送流程取消通知
     * 
     * @param approvalRecord 审批记录
     * @param cancelReason 取消原因
     */
    void sendProcessCancelledNotification(BProcessApprovalRecord approvalRecord, String cancelReason);

    /**
     * 发送超时提醒通知
     * 
     * @param approvalRecord 审批记录
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assigneeId 分配人ID
     * @param timeoutHours 超时小时数
     */
    void sendTimeoutReminderNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, Long timeoutHours);

    /**
     * 创建钉钉待办事项
     * 
     * @param approvalRecord 审批记录
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param assigneeId 分配人ID
     * @param dueTime 截止时间（毫秒时间戳）
     * @return 待办事项ID
     */
    String createDingTalkTodo(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, Long dueTime);

    /**
     * 完成钉钉待办事项
     * 
     * @param todoId 待办事项ID
     * @param assigneeId 完成人ID
     * @param result 完成结果
     */
    void completeDingTalkTodo(String todoId, Long assigneeId, String result);

    /**
     * 取消钉钉待办事项
     * 
     * @param todoId 待办事项ID
     * @param assigneeId 分配人ID
     * @param reason 取消原因
     */
    void cancelDingTalkTodo(String todoId, Long assigneeId, String reason);

    /**
     * 发送自定义通知
     * 
     * @param receiverUserIds 接收人ID列表
     * @param title 通知标题
     * @param content 通知内容
     * @param approvalRecord 审批记录
     * @param extraData 额外数据
     */
    void sendCustomNotification(List<Long> receiverUserIds, String title, String content, 
                               BProcessApprovalRecord approvalRecord, Map<String, Object> extraData);

    /**
     * 批量发送通知
     * 
     * @param notifications 通知列表
     * @return 发送结果统计
     */
    Map<String, Object> batchSendNotifications(List<Map<String, Object>> notifications);
}
