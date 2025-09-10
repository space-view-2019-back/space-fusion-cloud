package com.sf.process.service;

import com.sf.process.model.dto.ProcessApprovalOperateDTO;
import com.sf.process.model.entity.BProcessApprovalRecord;
import java.util.List;
import java.util.Map;

/**
 * 钉钉通知服务接口
 * 用于发送钉钉卡片消息和待办事项
 *
 * @author system
 * @since 2025-01-01
 */
public interface IDingTalkNotificationService {

    /**
     * 发送流程启动通知
     * 通知相关审批人有新的审批任务
     *
     * @param approvalRecord 审批记录
     * @param refInfo 业务数据
     */
    void sendProcessStartNotification(BProcessApprovalRecord approvalRecord, Map<String, Object> refInfo);

    /**
     * 发送审批操作通知
     * 通知流程参与者审批结果
     *
     * @param approvalRecord 审批记录
     * @param operateDTO 操作信息
     */
    void sendProcessOperateNotification(BProcessApprovalRecord approvalRecord, ProcessApprovalOperateDTO operateDTO);

    /**
     * 发送流程完成通知
     * 通知申请人和相关人员流程已完成
     *
     * @param approvalRecord 审批记录
     * @param finalResult 最终结果（通过/拒绝）
     */
    void sendProcessCompleteNotification(BProcessApprovalRecord approvalRecord, String finalResult);

    /**
     * 发送流程取消通知
     * 通知相关人员流程已被取消
     *
     * @param approvalRecord 审批记录
     * @param cancelReason 取消理由
     */
    void sendProcessCancelNotification(BProcessApprovalRecord approvalRecord, String cancelReason);

    /**
     * 发送待办提醒通知
     * 提醒审批人处理待办任务
     *
     * @param userIds 用户ID列表
     * @param approvalRecord 审批记录
     * @param reminderType 提醒类型（首次提醒、超时提醒等）
     */
    void sendPendingTaskReminder(List<Long> userIds, BProcessApprovalRecord approvalRecord, String reminderType);

    /**
     * 发送超时警告通知
     * 通知管理员和相关人员任务超时
     *
     * @param approvalRecord 审批记录
     * @param timeoutHours 超时小时数
     */
    void sendTimeoutWarningNotification(BProcessApprovalRecord approvalRecord, Long timeoutHours);

    /**
     * 创建钉钉待办事项
     * 在钉钉中为审批人创建待办
     *
     * @param approverUserId 审批人用户ID
     * @param approvalRecord 审批记录
     * @param taskInfo 任务信息
     * @return 待办事项ID
     */
    String createDingTalkTodoItem(Long approverUserId, BProcessApprovalRecord approvalRecord, Map<String, Object> taskInfo);

    /**
     * 完成钉钉待办事项
     * 审批完成后更新钉钉待办状态
     *
     * @param todoItemId 待办事项ID
     * @param approverUserId 审批人用户ID
     * @param operationResult 操作结果
     */
    void completeDingTalkTodoItem(String todoItemId, Long approverUserId, String operationResult);

    /**
     * 发送群组通知
     * 向指定钉钉群发送流程相关通知
     *
     * @param chatId 群聊ID
     * @param approvalRecord 审批记录
     * @param messageType 消息类型
     * @param customMessage 自定义消息内容
     */
    void sendGroupNotification(String chatId, BProcessApprovalRecord approvalRecord, 
                              String messageType, String customMessage);

    /**
     * 发送审批卡片消息
     * 发送结构化的审批卡片消息
     *
     * @param receiverUserIds 接收人用户ID列表
     * @param approvalRecord 审批记录
     * @param cardData 卡片数据
     * @param actionButtons 操作按钮配置
     */
    void sendApprovalCardMessage(List<Long> receiverUserIds, BProcessApprovalRecord approvalRecord,
                               Map<String, Object> cardData, List<Map<String, Object>> actionButtons);

    /**
     * 处理钉钉回调
     * 处理来自钉钉的用户操作回调
     *
     * @param callbackType 回调类型
     * @param callbackData 回调数据
     * @return 处理结果
     */
    Map<String, Object> handleDingTalkCallback(String callbackType, Map<String, Object> callbackData);

    /**
     * 批量发送通知
     * 批量发送多个通知消息
     *
     * @param notifications 通知列表，包含接收人、消息内容等信息
     * @return 发送结果统计
     */
    Map<String, Object> batchSendNotifications(List<Map<String, Object>> notifications);

    /**
     * 获取钉钉用户信息
     * 根据内部用户ID获取钉钉用户信息
     *
     * @param userIds 用户ID列表
     * @return 用户钉钉信息映射
     */
    Map<Long, Map<String, Object>> getDingTalkUserInfo(List<Long> userIds);

    /**
     * 验证钉钉配置
     * 验证钉钉相关配置是否正确
     *
     * @return 验证结果
     */
    boolean validateDingTalkConfiguration();
} 