package com.sf.process.listener;

import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.mq.service.IRocketMQService;
import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.service.IBProcessApprovalRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程任务监听器
 * 处理用户任务的创建、完成、转交、委派等事件
 * 
 * 注意：由于 Flowable 监听器需要在 BPMN 文件中配置，
 * 这里提供的是服务类，可以通过其他方式调用
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessTaskListener {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IRocketMQService rocketMQService;

    /**
     * 处理任务创建事件
     * 当审批任务送达时触发
     */
    public void handleTaskCreated(String processInstanceId, String taskId, String taskName, String assignee) {
        log.info("任务创建，任务ID：{}，任务名称：{}，分配人：{}", taskId, taskName, assignee);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 发送钉钉通知
            sendTaskNotification(approvalRecord, taskId, taskName, assignee, "TASK_CREATED");
            
            // 3. 创建钉钉待办（如果有分配人）
            if (assignee != null && !assignee.trim().isEmpty()) {
                createDingTalkTodo(approvalRecord, taskId, taskName, Long.valueOf(assignee));
            }

        } catch (Exception e) {
            log.error("处理任务创建事件失败，任务ID：{}", taskId, e);
        }
    }

    /**
     * 处理任务完成事件
     * 当审批任务完成时触发
     */
    public void handleTaskCompleted(String processInstanceId, String taskId, String taskName, String assignee, String outcome) {
        log.info("任务完成，任务ID：{}，任务名称：{}，完成人：{}，结果：{}", taskId, taskName, assignee, outcome);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 发送任务完成通知
            sendTaskNotification(approvalRecord, taskId, taskName, assignee, "TASK_COMPLETED");
            
            // 3. 完成钉钉待办
            if (assignee != null && !assignee.trim().isEmpty()) {
                completeDingTalkTodo(taskId, Long.valueOf(assignee), outcome);
            }

        } catch (Exception e) {
            log.error("处理任务完成事件失败，任务ID：{}", taskId, e);
        }
    }

    /**
     * 处理任务分配事件
     * 当任务转交或委派时触发
     */
    public void handleTaskAssignment(String processInstanceId, String taskId, String taskName, String newAssignee, String oldAssignee) {
        log.info("任务分配变更，任务ID：{}，任务名称：{}，新分配人：{}，原分配人：{}", taskId, taskName, newAssignee, oldAssignee);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 发送任务分配变更通知
            sendTaskNotification(approvalRecord, taskId, taskName, newAssignee, "TASK_ASSIGNMENT");
            
            // 3. 重新创建钉钉待办给新分配人
            if (newAssignee != null && !newAssignee.trim().isEmpty()) {
                createDingTalkTodo(approvalRecord, taskId, taskName, Long.valueOf(newAssignee));
            }

        } catch (Exception e) {
            log.error("处理任务分配事件失败，任务ID：{}", taskId, e);
        }
    }

    /**
     * 处理任务删除事件
     * 当任务被删除时触发
     */
    public void handleTaskDelete(String processInstanceId, String taskId, String taskName, String assignee) {
        log.info("任务删除，任务ID：{}，任务名称：{}，原分配人：{}", taskId, taskName, assignee);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 发送任务删除通知
            sendTaskNotification(approvalRecord, taskId, taskName, assignee, "TASK_DELETED");
            
            // 3. 取消钉钉待办
            if (assignee != null && !assignee.trim().isEmpty()) {
                cancelDingTalkTodo(taskId, Long.valueOf(assignee));
            }

        } catch (Exception e) {
            log.error("处理任务删除事件失败，任务ID：{}", taskId, e);
        }
    }

    /**
     * 发送任务通知
     */
    private void sendTaskNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, 
                                    String assignee, String eventType) {
        try {
            // 构建通知内容
            String title = "流程审批通知";
            String content = buildTaskNotificationContent(approvalRecord, taskName, assignee, eventType);
            
            // 确定接收人
            List<Long> receiverUserIds = determineReceivers(approvalRecord, assignee, eventType);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("task_name", taskName);
            cardInfoMap.put("event_type", eventType);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("task_id", taskId);

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务通知发送成功，任务ID：{}，事件类型：{}，接收人数：{}", 
                    taskId, eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务通知失败，任务ID：{}，事件类型：{}", taskId, eventType, e);
        }
    }

    /**
     * 创建钉钉待办
     */
    private void createDingTalkTodo(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId) {
        try {
            // TODO: 实现钉钉待办创建逻辑
            // 这里先使用占位符，实际实现需要调用钉钉API
            log.info("创建钉钉待办，审批记录ID：{}，任务ID：{}，任务名称：{}，分配人ID：{}", 
                    approvalRecord.getId(), taskId, taskName, assigneeId);
            
            // 实际实现示例：
            // 1. 构建待办内容
            // 2. 调用钉钉API创建待办
            // 3. 保存待办ID到数据库
            
        } catch (Exception e) {
            log.error("创建钉钉待办失败，任务ID：{}，分配人ID：{}", taskId, assigneeId, e);
        }
    }

    /**
     * 完成钉钉待办
     */
    private void completeDingTalkTodo(String taskId, Long assigneeId, String result) {
        try {
            // TODO: 实现钉钉待办完成逻辑
            log.info("完成钉钉待办，任务ID：{}，分配人ID：{}，结果：{}", taskId, assigneeId, result);
            
            // 实际实现示例：
            // 1. 根据任务ID查找待办记录
            // 2. 调用钉钉API更新待办状态
            // 3. 记录完成时间
            
        } catch (Exception e) {
            log.error("完成钉钉待办失败，任务ID：{}，分配人ID：{}", taskId, assigneeId, e);
        }
    }

    /**
     * 取消钉钉待办
     */
    private void cancelDingTalkTodo(String taskId, Long assigneeId) {
        try {
            // TODO: 实现钉钉待办取消逻辑
            log.info("取消钉钉待办，任务ID：{}，分配人ID：{}", taskId, assigneeId);
            
            // 实际实现示例：
            // 1. 根据任务ID查找待办记录
            // 2. 调用钉钉API取消待办
            // 3. 更新本地状态
            
        } catch (Exception e) {
            log.error("取消钉钉待办失败，任务ID：{}，分配人ID：{}", taskId, assigneeId, e);
        }
    }

    /**
     * 构建任务通知内容
     */
    private String buildTaskNotificationContent(BProcessApprovalRecord approvalRecord, String taskName, 
                                              String assignee, String eventType) {
        StringBuilder content = new StringBuilder();
        
        switch (eventType) {
            case "TASK_CREATED":
                content.append("您有新的审批任务：").append(taskName);
                break;
            case "TASK_COMPLETED":
                content.append("审批任务已完成：").append(taskName);
                break;
            case "TASK_ASSIGNMENT":
                content.append("审批任务已转交给您：").append(taskName);
                break;
            case "TASK_DELETED":
                content.append("审批任务已取消：").append(taskName);
                break;
            default:
                content.append("审批任务状态变更：").append(taskName);
                break;
        }
        
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n业务类型：").append(approvalRecord.getBusType());
        content.append("\n申请时间：").append(approvalRecord.getCreateAt());
        
        return content.toString();
    }

    /**
     * 确定接收人
     */
    private List<Long> determineReceivers(BProcessApprovalRecord approvalRecord, String assignee, String eventType) {
        List<Long> receivers = new ArrayList<>();
        
        // 如果是任务创建或分配，通知分配人
        if (("TASK_CREATED".equals(eventType) || "TASK_ASSIGNMENT".equals(eventType)) 
            && assignee != null && !assignee.trim().isEmpty()) {
            try {
                receivers.add(Long.valueOf(assignee));
            } catch (NumberFormatException e) {
                log.warn("分配人ID格式不正确：{}", assignee);
            }
        }
        
        // 如果是任务完成，通知申请人
        if ("TASK_COMPLETED".equals(eventType) && approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        return receivers;
    }
}