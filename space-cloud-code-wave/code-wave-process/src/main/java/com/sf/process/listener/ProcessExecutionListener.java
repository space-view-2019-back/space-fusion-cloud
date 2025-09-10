package com.sf.process.listener;

import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.mq.service.IRocketMQService;
import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.service.IBProcessApprovalRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程执行监听器
 * 处理流程实例开始、结束，或经过某个节点时的事件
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
public class ProcessExecutionListener {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IRocketMQService rocketMQService;

    /**
     * 处理流程开始事件
     * 当流程实例启动时触发
     */
    public void handleProcessStart(String processInstanceId, String businessKey) {
        log.info("流程启动，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 更新审批记录状态为进行中
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);

            // 3. 发送流程启动通知
            sendProcessNotification(approvalRecord, "PROCESS_STARTED", "流程已启动");

            // 4. 记录流程启动日志
            logProcessEvent(approvalRecord, "PROCESS_STARTED", "流程实例已启动");

        } catch (Exception e) {
            log.error("处理流程启动事件失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    /**
     * 处理流程结束事件
     * 当流程实例完成或终止时触发
     */
    public void handleProcessEnd(String processInstanceId, String businessKey, String endState) {
        log.info("流程结束，流程实例ID：{}，业务键：{}，结束状态：{}", processInstanceId, businessKey, endState);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 确定流程结束状态
            ProcessApprovalStatusEnum finalStatus = determineProcessEndStatus(endState);
            
            // 3. 更新审批记录状态
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, finalStatus, null);

            // 4. 发送流程结束通知
            String endMessage = buildProcessEndMessage(finalStatus);
            sendProcessNotification(approvalRecord, "PROCESS_ENDED", endMessage);

            // 5. 记录流程结束日志
            logProcessEvent(approvalRecord, "PROCESS_ENDED", "流程实例已结束，最终状态：" + finalStatus);

        } catch (Exception e) {
            log.error("处理流程结束事件失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    /**
     * 处理活动流转事件
     * 当流程经过某个节点时触发
     */
    public void handleActivityTake(String processInstanceId, String activityId, String activityName) {
        log.info("活动流转，流程实例ID：{}，活动ID：{}，活动名称：{}", processInstanceId, activityId, activityName);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 根据活动类型发送相应通知
            if (isUserTask(activityId)) {
                // 用户任务节点
                sendActivityNotification(approvalRecord, activityId, activityName, "USER_TASK_ENTERED");
            } else if (isServiceTask(activityId)) {
                // 服务任务节点
                sendActivityNotification(approvalRecord, activityId, activityName, "SERVICE_TASK_ENTERED");
            } else if (isGateway(activityId)) {
                // 网关节点
                sendActivityNotification(approvalRecord, activityId, activityName, "GATEWAY_ENTERED");
            } else {
                // 其他节点
                sendActivityNotification(approvalRecord, activityId, activityName, "ACTIVITY_ENTERED");
            }

            // 3. 记录活动流转日志
            logProcessEvent(approvalRecord, "ACTIVITY_TAKE", 
                String.format("流程进入活动：%s (%s)", activityName, activityId));

        } catch (Exception e) {
            log.error("处理活动流转事件失败，流程实例ID：{}，活动ID：{}", processInstanceId, activityId, e);
        }
    }

    /**
     * 发送流程通知
     */
    private void sendProcessNotification(BProcessApprovalRecord approvalRecord, String eventType, String message) {
        try {
            // 构建通知内容
            String title = "流程状态通知";
            String content = buildProcessNotificationContent(approvalRecord, eventType, message);
            
            // 确定接收人
            List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, eventType);
            
            if (receiverUserIds.isEmpty()) {
                log.warn("没有找到接收人，跳过发送通知");
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("event_type", eventType);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("business_type", String.valueOf(approvalRecord.getBusType()));

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程通知发送成功，流程实例ID：{}，事件类型：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程通知失败，流程实例ID：{}，事件类型：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, e);
        }
    }

    /**
     * 发送活动通知
     */
    private void sendActivityNotification(BProcessApprovalRecord approvalRecord, String activityId, 
                                        String activityName, String eventType) {
        try {
            // 构建通知内容
            String title = "流程节点通知";
            String content = buildActivityNotificationContent(approvalRecord, activityName, eventType);
            
            // 确定接收人
            List<Long> receiverUserIds = determineActivityReceivers(approvalRecord, activityId, eventType);
            
            if (receiverUserIds.isEmpty()) {
                log.debug("活动通知没有接收人，跳过发送，活动ID：{}", activityId);
                return;
            }

            // 构建钉钉卡片通知
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("title", title);
            cardInfoMap.put("content", content);
            cardInfoMap.put("event_type", eventType);
            cardInfoMap.put("activity_id", activityId);
            cardInfoMap.put("activity_name", activityName);
            cardInfoMap.put("process_id", approvalRecord.getProcessInstanceId());

            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeNotify(
                SystemCodeEnum.CODE_WAVE_PROCESS, 
                content, 
                receiverUserIds, 
                approvalRecord.getId(), 
                DingCardRedirectEnum.PROCESS_APPLY
            );

            // 发送MQ消息
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("活动通知发送成功，流程实例ID：{}，活动ID：{}，事件类型：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), activityId, eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送活动通知失败，流程实例ID：{}，活动ID：{}，事件类型：{}", 
                    approvalRecord.getProcessInstanceId(), activityId, eventType, e);
        }
    }

    /**
     * 确定流程结束状态
     */
    private ProcessApprovalStatusEnum determineProcessEndStatus(String endState) {
        // 根据流程变量或执行结果确定最终状态
        if ("APPROVED".equals(endState)) {
            return ProcessApprovalStatusEnum.COMPLETED;
        } else if ("REJECTED".equals(endState)) {
            return ProcessApprovalStatusEnum.REJECTED;
        } else if ("CANCELLED".equals(endState)) {
            return ProcessApprovalStatusEnum.CANCELLED;
        } else {
            return ProcessApprovalStatusEnum.TERMINATED;
        }
    }

    /**
     * 构建流程结束消息
     */
    private String buildProcessEndMessage(ProcessApprovalStatusEnum status) {
        switch (status) {
            case COMPLETED:
                return "流程审批已通过";
            case REJECTED:
                return "流程审批已拒绝";
            case TERMINATED:
                return "流程审批已终止";
            case CANCELLED:
                return "流程审批已取消";
            default:
                return "流程审批已结束";
        }
    }

    /**
     * 构建流程通知内容
     */
    private String buildProcessNotificationContent(BProcessApprovalRecord approvalRecord, String eventType, String message) {
        StringBuilder content = new StringBuilder();
        
        switch (eventType) {
            case "PROCESS_STARTED":
                content.append("流程审批已启动");
                break;
            case "PROCESS_ENDED":
                content.append("流程审批已结束：").append(message);
                break;
            default:
                content.append("流程状态变更：").append(message);
                break;
        }
        
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n业务类型：").append(approvalRecord.getBusType());
        content.append("\n申请时间：").append(approvalRecord.getCreateAt());
        
        return content.toString();
    }

    /**
     * 构建活动通知内容
     */
    private String buildActivityNotificationContent(BProcessApprovalRecord approvalRecord, String activityName, String eventType) {
        StringBuilder content = new StringBuilder();
        
        switch (eventType) {
            case "USER_TASK_ENTERED":
                content.append("流程进入审批节点：").append(activityName);
                break;
            case "SERVICE_TASK_ENTERED":
                content.append("流程进入服务节点：").append(activityName);
                break;
            case "GATEWAY_ENTERED":
                content.append("流程进入网关节点：").append(activityName);
                break;
            default:
                content.append("流程进入节点：").append(activityName);
                break;
        }
        
        content.append("\n流程实例ID：").append(approvalRecord.getProcessInstanceId());
        content.append("\n业务类型：").append(approvalRecord.getBusType());
        
        return content.toString();
    }

    /**
     * 确定流程通知接收人
     */
    private List<Long> determineProcessReceivers(BProcessApprovalRecord approvalRecord, String eventType) {
        List<Long> receivers = new ArrayList<>();
        
        // 流程启动和结束都通知申请人
        if (approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        // 流程结束还需要通知相关审批人
        if ("PROCESS_ENDED".equals(eventType)) {
            // TODO: 根据业务逻辑添加其他接收人
            // 比如：部门负责人、相关审批人等
        }
        
        return receivers;
    }

    /**
     * 确定活动通知接收人
     */
    private List<Long> determineActivityReceivers(BProcessApprovalRecord approvalRecord, String activityId, String eventType) {
        List<Long> receivers = new ArrayList<>();
        
        // 用户任务节点通知相关审批人
        if ("USER_TASK_ENTERED".equals(eventType)) {
            // TODO: 根据活动ID和业务逻辑确定审批人
            // 这里需要根据具体的流程定义来确定
        }
        
        // 其他节点可以通知申请人
        if (approvalRecord.getCreateBy() != null) {
            receivers.add(approvalRecord.getCreateBy());
        }
        
        return receivers;
    }

    /**
     * 判断是否为用户任务
     */
    private boolean isUserTask(String activityId) {
        // TODO: 根据活动ID或流程定义判断是否为用户任务
        return activityId != null && activityId.contains("userTask");
    }

    /**
     * 判断是否为服务任务
     */
    private boolean isServiceTask(String activityId) {
        // TODO: 根据活动ID或流程定义判断是否为服务任务
        return activityId != null && activityId.contains("serviceTask");
    }

    /**
     * 判断是否为网关
     */
    private boolean isGateway(String activityId) {
        // TODO: 根据活动ID或流程定义判断是否为网关
        return activityId != null && (activityId.contains("gateway") || activityId.contains("Gateway"));
    }

    /**
     * 记录流程事件日志
     */
    private void logProcessEvent(BProcessApprovalRecord approvalRecord, String eventType, String message) {
        log.info("流程事件记录，审批记录ID：{}，事件类型：{}，消息：{}", 
                approvalRecord.getId(), eventType, message);
        
        // TODO: 可以在这里添加更详细的事件日志记录
        // 比如：保存到数据库、发送到日志系统等
    }
}