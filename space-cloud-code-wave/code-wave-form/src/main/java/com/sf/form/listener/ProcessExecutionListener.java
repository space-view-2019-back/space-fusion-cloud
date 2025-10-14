package com.sf.form.listener;

import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.model.vo.ProcessVersionVO;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IBProcessVersionService;
import com.sf.form.service.ProcessCardMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    private final IBProcessDefinitionService processDefinitionService;
    private final IBProcessVersionService processVersionService;
    private final ProcessCardMessageService cardMessageService;

    /**
     * 处理流程开始事件
     * 当流程实例启动时触发
     */
    public void handleProcessStart(String processInstanceId, String businessKey, String deploymentId, String processDefinitionId) {
        log.info("流程启动，流程实例ID：{}，业务键：{}，部署ID：{}，流程定义ID：{}", 
            processInstanceId, businessKey, deploymentId, processDefinitionId);

        try {
            // 1. 优先通过businessKey（审批记录ID）获取审批记录
            BProcessApprovalRecord approvalRecord = null;
            if (businessKey != null && !businessKey.trim().isEmpty()) {
                try {
                    Long approvalRecordId = Long.valueOf(businessKey);
                    approvalRecord = approvalRecordService.getById(approvalRecordId);
                    log.info("通过businessKey查询到审批记录，ID：{}", approvalRecordId);
                } catch (NumberFormatException e) {
                    log.warn("businessKey格式不正确，无法转换为Long类型：{}", businessKey);
                }
            }
            
            // 2. 如果businessKey查询失败，再通过processInstanceId查询（兜底方案）
            if (approvalRecord == null) {
                approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
                log.info("通过processInstanceId查询到审批记录，processInstanceId：{}", processInstanceId);
            }
            
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，processInstanceId：{}，businessKey：{}", processInstanceId, businessKey);
                return;
            }
            
            // 3. 确保processInstanceId字段已更新（用于其他查询场景）
            if (!processInstanceId.equals(approvalRecord.getProcessInstanceId())) {
                approvalRecord.setProcessInstanceId(processInstanceId);
                approvalRecordService.updateById(approvalRecord);
                log.info("更新审批记录的processInstanceId：{}", processInstanceId);
            }

            // 4. 验证审批记录是否有卡片数据
            if (approvalRecord.getCardDataInfo() == null || approvalRecord.getCardDataInfo().trim().isEmpty()) {
                log.warn("审批记录缺少卡片数据，审批记录ID：{}", approvalRecord.getId());
                return;
            }

            // 5. 更新审批记录状态为进行中
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
            
            // 6. 更新当前节点信息（流程启动时通常没有具体节点，设置为启动节点）
            approvalRecordService.updateProcessInfo(processInstanceId, "流程启动", null, null);

            // 7. 发送流程启动通知卡片（使用预存的卡片数据）
            List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, "PROCESS_STARTED");
            cardMessageService.sendProcessNotificationCardWithStoredData(approvalRecord, receiverUserIds, "PROCESS_STARTED", "流程已启动");

            // 6. 记录流程启动日志
            logProcessEvent(approvalRecord, "PROCESS_STARTED", "流程实例已启动");

        } catch (Exception e) {
            log.error("处理流程启动事件失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    /**
     * 处理流程结束事件
     * 当流程实例完成或终止时触发
     */
    public void handleProcessEnd(String processInstanceId, String businessKey, String endState, String deploymentId, String processDefinitionId) {
        log.info("流程结束，流程实例ID：{}，业务键：{}，结束状态：{}，部署ID：{}，流程定义ID：{}", 
            processInstanceId, businessKey, endState, deploymentId, processDefinitionId);

        try {
            // 1. 优先通过businessKey（审批记录ID）获取审批记录
            BProcessApprovalRecord approvalRecord = null;
            if (businessKey != null && !businessKey.trim().isEmpty()) {
                try {
                    Long approvalRecordId = Long.valueOf(businessKey);
                    approvalRecord = approvalRecordService.getById(approvalRecordId);
                    log.info("通过businessKey查询到审批记录，ID：{}", approvalRecordId);
                } catch (NumberFormatException e) {
                    log.warn("businessKey格式不正确，无法转换为Long类型：{}", businessKey);
                }
            }
            
            // 2. 如果businessKey查询失败，再通过processInstanceId查询（兜底方案）
            if (approvalRecord == null) {
                approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
                log.info("通过processInstanceId查询到审批记录，processInstanceId：{}", processInstanceId);
            }
            
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，processInstanceId：{}，businessKey：{}", processInstanceId, businessKey);
                return;
            }

            // 3. 验证审批记录是否有卡片数据
            if (approvalRecord.getCardDataInfo() == null || approvalRecord.getCardDataInfo().trim().isEmpty()) {
                log.warn("审批记录缺少卡片数据，审批记录ID：{}", approvalRecord.getId());
                return;
            }

            // 4. 确定流程结束状态
            ProcessApprovalStatusEnum finalStatus = determineProcessEndStatus(endState);
            
            // 5. 更新审批记录状态
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, finalStatus, null);
            
            // 6. 更新审批完成时间
            approvalRecordService.updateFinishTime(processInstanceId, LocalDateTime.now());
            
            // 7. 更新当前节点为结束状态
            String endNodeName = buildProcessEndNodeName(finalStatus);
            approvalRecordService.updateProcessInfo(processInstanceId, endNodeName, null, null);

            // 8. 发送流程状态更新卡片
            cardMessageService.sendProcessStatusUpdateCard(processInstanceId, finalStatus);

            // 9. 发送流程结束通知卡片（使用预存的卡片数据）
            String endMessage = buildProcessEndMessage(finalStatus);
            List<Long> receiverUserIds = determineProcessReceivers(approvalRecord, "PROCESS_ENDED");
            cardMessageService.sendProcessNotificationCardWithStoredData(approvalRecord, receiverUserIds, "PROCESS_ENDED", endMessage);

            // 9. 记录流程结束日志
            logProcessEvent(approvalRecord, "PROCESS_ENDED", "流程实例已结束，最终状态：" + finalStatus);

        } catch (Exception e) {
            log.error("处理流程结束事件失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    /**
     * 处理活动流转事件
     * 当流程经过某个节点时触发
     */
    public void handleActivityTake(String processInstanceId, String activityId, String activityName, String deploymentId, String processDefinitionId) {
        log.info("活动流转，流程实例ID：{}，活动ID：{}，活动名称：{}，部署ID：{}，流程定义ID：{}", 
            processInstanceId, activityId, activityName, deploymentId, processDefinitionId);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 验证审批记录是否有卡片数据
            if (approvalRecord.getCardDataInfo() == null || approvalRecord.getCardDataInfo().trim().isEmpty()) {
                log.warn("审批记录缺少卡片数据，审批记录ID：{}", approvalRecord.getId());
                return;
            }

            // 3. 更新当前节点信息
            approvalRecordService.updateProcessInfo(processInstanceId, activityName, null, null);
            
            // 4. 根据活动类型发送相应通知
            String eventType;
            if (isUserTask(activityId)) {
                // 用户任务节点
                eventType = "USER_TASK_ENTERED";
            } else if (isServiceTask(activityId)) {
                // 服务任务节点
                eventType = "SERVICE_TASK_ENTERED";
            } else if (isGateway(activityId)) {
                // 网关节点
                eventType = "GATEWAY_ENTERED";
            } else {
                // 其他节点
                eventType = "ACTIVITY_ENTERED";
            }

            // 5. 发送活动通知卡片（使用预存的卡片数据）
            List<Long> receiverUserIds = determineActivityReceivers(approvalRecord, activityId, eventType);
            cardMessageService.sendProcessNotificationCardWithStoredData(approvalRecord, receiverUserIds, eventType, 
                String.format("流程进入活动：%s", activityName));

            // 6. 记录活动流转日志
            logProcessEvent(approvalRecord, "ACTIVITY_TAKE", 
                String.format("流程进入活动：%s (%s)", activityName, activityId));

        } catch (Exception e) {
            log.error("处理活动流转事件失败，流程实例ID：{}，活动ID：{}", processInstanceId, activityId, e);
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
     * 构建流程结束节点名称
     */
    private String buildProcessEndNodeName(ProcessApprovalStatusEnum status) {
        switch (status) {
            case COMPLETED:
                return "审批通过";
            case REJECTED:
                return "审批拒绝";
            case TERMINATED:
                return "流程终止";
            case CANCELLED:
                return "流程取消";
            default:
                return "流程结束";
        }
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