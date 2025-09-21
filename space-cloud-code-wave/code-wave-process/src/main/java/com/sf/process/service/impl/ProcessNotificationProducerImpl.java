package com.sf.process.service.impl;

import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.mq.service.IRocketMQService;
import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.service.IProcessNotificationProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程通知生产者服务实现类
 * 负责发送流程相关的钉钉通知和待办消息
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessNotificationProducerImpl implements IProcessNotificationProducer {

    private final IRocketMQService rocketMQService;

    @Override
    public void sendTaskCreatedNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId) {
        log.info("发送任务创建通知，审批记录ID：{}，任务ID：{}，任务名称：{}，分配人ID：{}", 
                approvalRecord.getId(), taskId, taskName, assigneeId);

        try {
            // 构建通知内容
            String title = "新的审批任务";
            String content = buildTaskCreatedContent(approvalRecord, taskName);
            
            // 确定接收人
            List<Long> receiverUserIds = new ArrayList<>();
            if (assigneeId != null) {
                receiverUserIds.add(assigneeId);
            }
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送任务创建通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("task_name", taskName);
            cardInfoMap.put("task_id", taskId);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("notification_type", "TASK_CREATED");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务创建通知发送成功，任务ID：{}，接收人数：{}", taskId, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务创建通知失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void sendTaskCompletedNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, String result) {
        log.info("发送任务完成通知，审批记录ID：{}，任务ID：{}，任务名称：{}，完成人ID：{}，结果：{}", 
                approvalRecord.getId(), taskId, taskName, assigneeId, result);

        try {
            // 构建通知内容
            String title = "审批任务已完成";
            String content = buildTaskCompletedContent(approvalRecord, taskName, result);
            
            // 确定接收人（通知申请人和相关审批人）
            List<Long> receiverUserIds = determineTaskCompletedReceivers(approvalRecord, assigneeId);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送任务完成通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("task_name", taskName);
            cardInfoMap.put("task_id", taskId);
            cardInfoMap.put("result", result);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("notification_type", "TASK_COMPLETED");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务完成通知发送成功，任务ID：{}，接收人数：{}", taskId, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务完成通知失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void sendTaskAssignmentNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long newAssigneeId, Long oldAssigneeId) {
        log.info("发送任务分配变更通知，审批记录ID：{}，任务ID：{}，任务名称：{}，新分配人ID：{}，原分配人ID：{}", 
                approvalRecord.getId(), taskId, taskName, newAssigneeId, oldAssigneeId);

        try {
            // 构建通知内容
            String title = "审批任务已转交";
            String content = buildTaskAssignmentContent(approvalRecord, taskName, newAssigneeId, oldAssigneeId);
            
            // 确定接收人（通知新分配人）
            List<Long> receiverUserIds = new ArrayList<>();
            if (newAssigneeId != null) {
                receiverUserIds.add(newAssigneeId);
            }
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送任务分配变更通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("task_name", taskName);
            cardInfoMap.put("task_id", taskId);
            cardInfoMap.put("new_assignee_id", String.valueOf(newAssigneeId));
            cardInfoMap.put("old_assignee_id", String.valueOf(oldAssigneeId));
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("notification_type", "TASK_ASSIGNMENT");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务分配变更通知发送成功，任务ID：{}，接收人数：{}", taskId, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务分配变更通知失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void sendProcessStartedNotification(BProcessApprovalRecord approvalRecord) {
        log.info("发送流程启动通知，审批记录ID：{}，流程实例ID：{}", 
                approvalRecord.getId(), approvalRecord.getProcessInstanceId());

        try {
            // 构建通知内容
            String title = "流程审批已启动";
            String content = buildProcessStartedContent(approvalRecord);
            
            // 确定接收人（通知申请人）
            List<Long> receiverUserIds = new ArrayList<>();
            if (approvalRecord.getCreateBy() != null) {
                receiverUserIds.add(approvalRecord.getCreateBy());
            }
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送流程启动通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("business_type", String.valueOf(approvalRecord.getBusType()));
            cardInfoMap.put("notification_type", "PROCESS_STARTED");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程启动通知发送成功，流程实例ID：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程启动通知失败，流程实例ID：{}", approvalRecord.getProcessInstanceId(), e);
        }
    }

    @Override
    public void sendProcessCompletedNotification(BProcessApprovalRecord approvalRecord, String finalStatus) {
        log.info("发送流程完成通知，审批记录ID：{}，流程实例ID：{}，最终状态：{}", 
                approvalRecord.getId(), approvalRecord.getProcessInstanceId(), finalStatus);

        try {
            // 构建通知内容
            String title = "流程审批已完成";
            String content = buildProcessCompletedContent(approvalRecord, finalStatus);
            
            // 确定接收人（通知申请人和相关审批人）
            List<Long> receiverUserIds = determineProcessCompletedReceivers(approvalRecord);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送流程完成通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("final_status", finalStatus);
            cardInfoMap.put("business_type", String.valueOf(approvalRecord.getBusType()));
            cardInfoMap.put("notification_type", "PROCESS_COMPLETED");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程完成通知发送成功，流程实例ID：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程完成通知失败，流程实例ID：{}", approvalRecord.getProcessInstanceId(), e);
        }
    }

    @Override
    public void sendProcessCancelledNotification(BProcessApprovalRecord approvalRecord, String cancelReason) {
        log.info("发送流程取消通知，审批记录ID：{}，流程实例ID：{}，取消原因：{}", 
                approvalRecord.getId(), approvalRecord.getProcessInstanceId(), cancelReason);

        try {
            // 构建通知内容
            String title = "流程审批已取消";
            String content = buildProcessCancelledContent(approvalRecord, cancelReason);
            
            // 确定接收人（通知申请人和相关审批人）
            List<Long> receiverUserIds = determineProcessCancelledReceivers(approvalRecord);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送流程取消通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("cancel_reason", cancelReason);
            cardInfoMap.put("business_type", String.valueOf(approvalRecord.getBusType()));
            cardInfoMap.put("notification_type", "PROCESS_CANCELLED");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程取消通知发送成功，流程实例ID：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程取消通知失败，流程实例ID：{}", approvalRecord.getProcessInstanceId(), e);
        }
    }

    @Override
    public void sendTimeoutReminderNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, Long timeoutHours) {
        log.info("发送超时提醒通知，审批记录ID：{}，任务ID：{}，任务名称：{}，分配人ID：{}，超时小时数：{}", 
                approvalRecord.getId(), taskId, taskName, assigneeId, timeoutHours);

        try {
            // 构建通知内容
            String title = "审批任务超时提醒";
            String content = buildTimeoutReminderContent(approvalRecord, taskName, timeoutHours);
            
            // 确定接收人（通知分配人和相关管理人员）
            List<Long> receiverUserIds = determineTimeoutReminderReceivers(approvalRecord, assigneeId);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送超时提醒通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("task_name", taskName);
            cardInfoMap.put("task_id", taskId);
            cardInfoMap.put("timeout_hours", String.valueOf(timeoutHours));
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("notification_type", "TIMEOUT_REMINDER");

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("超时提醒通知发送成功，任务ID：{}，接收人数：{}", taskId, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送超时提醒通知失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public String createDingTalkTodo(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId, Long dueTime) {
        log.info("创建钉钉待办，审批记录ID：{}，任务ID：{}，任务名称：{}，分配人ID：{}，截止时间：{}", 
                approvalRecord.getId(), taskId, taskName, assigneeId, dueTime);

        try {
            // TODO: 实现钉钉待办创建逻辑
            // 这里先使用占位符，实际实现需要调用钉钉API
            
            String todoId = "todo_" + taskId + "_" + System.currentTimeMillis();
            
            log.info("钉钉待办创建成功（占位符），待办ID：{}，任务ID：{}", todoId, taskId);
            
            // 实际实现示例：
            // 1. 构建待办内容
            // 2. 调用钉钉API创建待办
            // 3. 保存待办ID到数据库
            
            return todoId;
            
        } catch (Exception e) {
            log.error("创建钉钉待办失败，任务ID：{}，分配人ID：{}", taskId, assigneeId, e);
            return null;
        }
    }

    @Override
    public void completeDingTalkTodo(String todoId, Long assigneeId, String result) {
        log.info("完成钉钉待办，待办ID：{}，完成人ID：{}，结果：{}", todoId, assigneeId, result);

        try {
            // TODO: 实现钉钉待办完成逻辑
            log.info("钉钉待办完成成功（占位符），待办ID：{}", todoId);
            
            // 实际实现示例：
            // 1. 根据待办ID查找待办记录
            // 2. 调用钉钉API更新待办状态
            // 3. 记录完成时间
            
        } catch (Exception e) {
            log.error("完成钉钉待办失败，待办ID：{}，完成人ID：{}", todoId, assigneeId, e);
        }
    }

    @Override
    public void cancelDingTalkTodo(String todoId, Long assigneeId, String reason) {
        log.info("取消钉钉待办，待办ID：{}，分配人ID：{}，原因：{}", todoId, assigneeId, reason);

        try {
            // TODO: 实现钉钉待办取消逻辑
            log.info("钉钉待办取消成功（占位符），待办ID：{}", todoId);
            
            // 实际实现示例：
            // 1. 根据待办ID查找待办记录
            // 2. 调用钉钉API取消待办
            // 3. 更新本地状态
            
        } catch (Exception e) {
            log.error("取消钉钉待办失败，待办ID：{}，分配人ID：{}", todoId, assigneeId, e);
        }
    }

    @Override
    public void sendCustomNotification(List<Long> receiverUserIds, String title, String content, 
                                      BProcessApprovalRecord approvalRecord, Map<String, Object> extraData) {
        log.info("发送自定义通知，审批记录ID：{}，标题：{}，接收人数：{}", 
                approvalRecord.getId(), title, receiverUserIds.size());

        try {
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送自定义通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("notification_type", "CUSTOM");
            
            // 添加额外数据
            if (extraData != null) {
                extraData.forEach((key, value) -> cardInfoMap.put(key, String.valueOf(value)));
            }

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("自定义通知发送成功，审批记录ID：{}，接收人数：{}", 
                    approvalRecord.getId(), receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送自定义通知失败，审批记录ID：{}", approvalRecord.getId(), e);
        }
    }

    @Override
    public Map<String, Object> batchSendNotifications(List<Map<String, Object>> notifications) {
        log.info("批量发送通知，通知数量：{}", notifications.size());

        Map<String, Object> result = new HashMap<>();
        int successCount = 0;
        int failureCount = 0;

        try {
            for (Map<String, Object> notification : notifications) {
                try {
                    // 解析通知参数
                    @SuppressWarnings("unchecked")
                    List<Long> receiverUserIds = (List<Long>) notification.get("receiverUserIds");
                    String title = (String) notification.get("title");
                    String content = (String) notification.get("content");
                    BProcessApprovalRecord approvalRecord = (BProcessApprovalRecord) notification.get("approvalRecord");
                    @SuppressWarnings("unchecked")
                    Map<String, Object> extraData = (Map<String, Object>) notification.get("extraData");

                    // 发送通知
                    sendCustomNotification(receiverUserIds, title, content, approvalRecord, extraData);
                    successCount++;

                } catch (Exception e) {
                    log.error("批量发送通知中的单个通知失败", e);
                    failureCount++;
                }
            }

            result.put("totalCount", notifications.size());
            result.put("successCount", successCount);
            result.put("failureCount", failureCount);
            result.put("success", failureCount == 0);

            log.info("批量发送通知完成，总数：{}，成功：{}，失败：{}", 
                    notifications.size(), successCount, failureCount);

        } catch (Exception e) {
            log.error("批量发送通知失败", e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }

        return result;
    }

    // ==================== 私有方法 ====================

    /**
     * 构建任务创建通知内容
     */
    private String buildTaskCreatedContent(BProcessApprovalRecord approvalRecord, String taskName) {
        StringBuilder content = new StringBuilder();
        content.append("您有新的审批任务：").append(taskName);
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n业务类型：").append(approvalRecord.getBusType());
        content.append("\n申请时间：").append(formatDateTime(approvalRecord.getCreateAt()));
        return content.toString();
    }

    /**
     * 构建任务完成通知内容
     */
    private String buildTaskCompletedContent(BProcessApprovalRecord approvalRecord, String taskName, String result) {
        StringBuilder content = new StringBuilder();
        content.append("审批任务已完成：").append(taskName);
        content.append("\n审批结果：").append(result);
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n完成时间：").append(formatDateTime(LocalDateTime.now()));
        return content.toString();
    }

    /**
     * 构建任务分配变更通知内容
     */
    private String buildTaskAssignmentContent(BProcessApprovalRecord approvalRecord, String taskName, Long newAssigneeId, Long oldAssigneeId) {
        StringBuilder content = new StringBuilder();
        content.append("审批任务已转交给您：").append(taskName);
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n转交时间：").append(formatDateTime(LocalDateTime.now()));
        return content.toString();
    }

    /**
     * 构建流程启动通知内容
     */
    private String buildProcessStartedContent(BProcessApprovalRecord approvalRecord) {
        StringBuilder content = new StringBuilder();
        content.append("您的审批流程已启动");
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n业务类型：").append(approvalRecord.getBusType());
        content.append("\n启动时间：").append(formatDateTime(approvalRecord.getCreateAt()));
        return content.toString();
    }

    /**
     * 构建流程完成通知内容
     */
    private String buildProcessCompletedContent(BProcessApprovalRecord approvalRecord, String finalStatus) {
        StringBuilder content = new StringBuilder();
        content.append("审批流程已完成");
        content.append("\n最终状态：").append(finalStatus);
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n完成时间：").append(formatDateTime(LocalDateTime.now()));
        return content.toString();
    }

    /**
     * 构建流程取消通知内容
     */
    private String buildProcessCancelledContent(BProcessApprovalRecord approvalRecord, String cancelReason) {
        StringBuilder content = new StringBuilder();
        content.append("审批流程已取消");
        content.append("\n取消原因：").append(cancelReason);
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n取消时间：").append(formatDateTime(LocalDateTime.now()));
        return content.toString();
    }

    /**
     * 构建超时提醒通知内容
     */
    private String buildTimeoutReminderContent(BProcessApprovalRecord approvalRecord, String taskName, Long timeoutHours) {
        StringBuilder content = new StringBuilder();
        content.append("审批任务超时提醒：").append(taskName);
        content.append("\n超时时间：").append(timeoutHours).append("小时");
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n提醒时间：").append(formatDateTime(LocalDateTime.now()));
        return content.toString();
    }

    /**
     * 确定任务完成通知接收人
     */
    private List<Long> determineTaskCompletedReceivers(BProcessApprovalRecord approvalRecord, Long assigneeId) {
        List<Long> receivers = new ArrayList<>();
        
        // 通知申请人
        if (approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        // 通知完成人（如果不是申请人）
        if (assigneeId != null && !assigneeId.equals(approvalRecord.getCreateBy())) {
            receivers.add(assigneeId);
        }
        
        return receivers;
    }

    /**
     * 确定流程完成通知接收人
     */
    private List<Long> determineProcessCompletedReceivers(BProcessApprovalRecord approvalRecord) {
        List<Long> receivers = new ArrayList<>();
        
        // 通知申请人
        if (approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        // TODO: 根据业务逻辑添加其他接收人
        // 比如：部门负责人、相关审批人等
        
        return receivers;
    }

    /**
     * 确定流程取消通知接收人
     */
    private List<Long> determineProcessCancelledReceivers(BProcessApprovalRecord approvalRecord) {
        List<Long> receivers = new ArrayList<>();
        
        // 通知申请人
        if (approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        // TODO: 根据业务逻辑添加其他接收人
        
        return receivers;
    }

    /**
     * 确定超时提醒通知接收人
     */
    private List<Long> determineTimeoutReminderReceivers(BProcessApprovalRecord approvalRecord, Long assigneeId) {
        List<Long> receivers = new ArrayList<>();
        
        // 通知分配人
        if (assigneeId != null) {
            receivers.add(assigneeId);
        }
        
        // TODO: 根据业务逻辑添加管理人员
        
        return receivers;
    }

    /**
     * 格式化日期时间
     */
    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "未知时间";
        }
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
