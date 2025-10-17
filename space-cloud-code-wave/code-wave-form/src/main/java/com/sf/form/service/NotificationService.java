package com.sf.form.service;

import com.sf.form.enums.BusNodeApprovalStatusEnum;
import com.sf.form.model.dto.ProcessApprovalOperateDTO;
import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.service.BProcessNodeApprovalRecordService;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.ProcessCardMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 抄送通知服务
 * 用于处理流程中的抄送节点，向指定用户发送抄送通知
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService implements JavaDelegate {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final ProcessCardMessageService cardMessageService;
    private final BProcessNodeApprovalRecordService processNodeApprovalRecordService;

    @Override
    public void execute(DelegateExecution execution) {
        log.info("执行抄送通知，流程实例ID: {}", execution.getProcessInstanceId());
        
        try {
            // 1. 获取流程实例ID
            String processInstanceId = execution.getProcessInstanceId();
            
            // 2. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 3. 验证审批记录是否有卡片数据
            if (approvalRecord.getCardDataInfo() == null || approvalRecord.getCardDataInfo().trim().isEmpty()) {
                log.warn("审批记录缺少卡片数据，审批记录ID：{}", approvalRecord.getId());
                return;
            }

            // 4. 获取抄送接收人列表
            List<Long> ccReceivers = getCcReceivers(execution);
            if (ccReceivers.isEmpty()) {
                log.warn("没有找到抄送接收人，跳过抄送通知，流程实例ID：{}", processInstanceId);
                return;
            }

            // 5. 发送抄送通知
            sendCcNotification(approvalRecord, ccReceivers, execution);
            
            // 6. 记录抄送节点审批状态为已通过
            recordCcNodeApprovalStatus(approvalRecord, execution);
            
            log.info("抄送通知执行完成，流程实例ID：{}，抄送人数：{}", processInstanceId, ccReceivers.size());
            
        } catch (Exception e) {
            log.error("执行抄送通知失败，流程实例ID：{}", execution.getProcessInstanceId(), e);
        }
    }

    /**
     * 发送抄送通知
     * 向指定用户发送抄送通知卡片
     * 
     * @param approvalRecord 审批记录
     * @param ccReceivers 抄送接收人列表
     * @param execution 流程执行上下文
     */
    public void sendCcNotification(BProcessApprovalRecord approvalRecord, List<Long> ccReceivers, DelegateExecution execution) {
        try {
            // 构建抄送通知消息
            String ccMessage = buildCcNotificationMessage(approvalRecord, execution);
            
            // 发送抄送通知卡片
            cardMessageService.sendProcessNotificationCardWithStoredData(
                approvalRecord, 
                ccReceivers, 
                "CC_NOTIFICATION", 
                ccMessage,
                "抄送通知"
            );
            
            log.info("抄送通知发送成功，审批记录ID：{}，抄送人数：{}", 
                    approvalRecord.getId(), ccReceivers.size());
            
        } catch (Exception e) {
            log.error("发送抄送通知失败，审批记录ID：{}", approvalRecord.getId(), e);
        }
    }

    /**
     * 获取抄送接收人列表
     * 从流程变量中获取抄送接收人信息
     * 
     * @param execution 流程执行上下文
     * @return 抄送接收人ID列表
     */
    private List<Long> getCcReceivers(DelegateExecution execution) {
        List<Long> ccReceivers = new ArrayList<>();
        
        try {
            // 从流程变量中获取抄送接收人
            // 支持多种变量名格式
            String[] ccVariableNames = {
                "ccUsers", "ccUserIds", "copyToUsers", "copyToUserIds", 
                "抄送用户", "抄送用户ID", "cc_receivers", "cc_receiver_ids"
            };
            
            for (String variableName : ccVariableNames) {
                Object ccUsers = execution.getVariable(variableName);
                if (ccUsers != null) {
                    ccReceivers.addAll(parseCcUsers(ccUsers));
                    if (!ccReceivers.isEmpty()) {
                        log.debug("从流程变量 {} 获取到抄送接收人：{}", variableName, ccReceivers);
                        break;
                    }
                }
            }
            
            // 如果从流程变量中没有获取到，尝试从当前活动ID获取
            if (ccReceivers.isEmpty()) {
                String currentActivityId = execution.getCurrentActivityId();
                ccReceivers = getCcReceiversByActivityId(currentActivityId);
            }
            
        } catch (Exception e) {
            log.warn("获取抄送接收人失败", e);
        }
        
        return ccReceivers;
    }

    /**
     * 解析抄送用户数据
     * 支持多种数据格式：字符串、数字、列表等
     * 
     * @param ccUsers 抄送用户数据
     * @return 用户ID列表
     */
    private List<Long> parseCcUsers(Object ccUsers) {
        List<Long> userIds = new ArrayList<>();
        
        try {
            if (ccUsers instanceof String) {
                // 字符串格式，支持逗号分隔
                String[] userStrs = ((String) ccUsers).split(",");
                for (String userStr : userStrs) {
                    userStr = userStr.trim();
                    if (!userStr.isEmpty()) {
                        userIds.add(Long.valueOf(userStr));
                    }
                }
            } else if (ccUsers instanceof Number) {
                // 单个数字
                userIds.add(((Number) ccUsers).longValue());
            } else if (ccUsers instanceof List) {
                // 列表格式
                List<?> userList = (List<?>) ccUsers;
                for (Object user : userList) {
                    if (user instanceof Number) {
                        userIds.add(((Number) user).longValue());
                    } else if (user instanceof String) {
                        userIds.add(Long.valueOf((String) user));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析抄送用户数据失败，数据：{}", ccUsers, e);
        }
        
        return userIds;
    }

    /**
     * 根据活动ID获取抄送接收人
     * 可以根据活动ID配置不同的抄送接收人
     * 
     * @param activityId 活动ID
     * @return 抄送接收人ID列表
     */
    private List<Long> getCcReceiversByActivityId(String activityId) {
        List<Long> ccReceivers = new ArrayList<>();
        
        try {
            // TODO: 根据活动ID从配置中获取抄送接收人
            // 这里可以根据具体的业务需求来实现
            // 例如：从数据库配置表、配置文件等获取
            
            if (activityId != null) {
                log.debug("根据活动ID获取抄送接收人，活动ID：{}", activityId);
                
                // 示例：根据活动ID匹配不同的抄送规则
                if (activityId.contains("cc_")) {
                    // 从活动ID中提取用户ID
                    String[] parts = activityId.split("_");
                    for (String part : parts) {
                        if (part.matches("\\d+")) {
                            ccReceivers.add(Long.valueOf(part));
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            log.warn("根据活动ID获取抄送接收人失败，活动ID：{}", activityId, e);
        }
        
        return ccReceivers;
    }

    /**
     * 构建抄送通知消息
     * 
     * @param approvalRecord 审批记录
     * @param execution 流程执行上下文
     * @return 抄送通知消息
     */
    private String buildCcNotificationMessage(BProcessApprovalRecord approvalRecord, DelegateExecution execution) {
        try {
            // 获取当前活动名称
            String currentActivityName = execution.getCurrentActivityId();
            if (currentActivityName == null || currentActivityName.trim().isEmpty()) {
                currentActivityName = "抄送节点";
            }
            
            // 构建抄送消息
            StringBuilder message = new StringBuilder();
            message.append("您收到一条抄送通知：\n");
            message.append("审批编号：").append(approvalRecord.getApprovalNo() != null ? approvalRecord.getApprovalNo() : "未设置").append("\n");
            message.append("申请人：").append(approvalRecord.getCreateBy()).append("\n");
            message.append("当前节点：").append(currentActivityName).append("\n");
            message.append("抄送时间：").append(java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
            return message.toString();
            
        } catch (Exception e) {
            log.warn("构建抄送通知消息失败", e);
            return "您收到一条抄送通知，请查看流程详情。";
        }
    }

    /**
     * 记录抄送节点审批状态为已通过
     * 调用BProcessApprovalRecordServiceImpl的recordNodeApprovalStatus方法
     * 
     * @param approvalRecord 审批记录
     * @param execution 流程执行上下文
     */
    private void recordCcNodeApprovalStatus(BProcessApprovalRecord approvalRecord, DelegateExecution execution) {
        try {
            log.info("开始记录抄送节点审批状态，流程实例ID：{}", execution.getProcessInstanceId());
            
            // 创建ProcessApprovalOperateDTO对象
            ProcessApprovalOperateDTO operateDTO = new ProcessApprovalOperateDTO();
            operateDTO.setApprovalRecordId(approvalRecord.getId());
            operateDTO.setTaskId(execution.getCurrentActivityId());
            operateDTO.setOperationType("APPROVE"); // 抄送节点默认为通过
            operateDTO.setComment("抄送节点自动通过");
            
            // 设置业务节点审批状态为已通过
            BusNodeApprovalStatusEnum busNodeApprovalStatus = BusNodeApprovalStatusEnum.APPROVED;
            
            // 调用BProcessApprovalRecordServiceImpl的recordNodeApprovalStatus方法
            // 由于该方法是private，我们需要通过反射或者创建一个public方法来调用
            // 这里我们创建一个临时的ProcessApprovalOperateDTO来记录状态
            recordNodeApprovalStatusForCc(approvalRecord, operateDTO, busNodeApprovalStatus);
            
            log.info("抄送节点审批状态记录成功，流程实例ID：{}", execution.getProcessInstanceId());
            
        } catch (Exception e) {
            log.error("记录抄送节点审批状态失败，流程实例ID：{}", execution.getProcessInstanceId(), e);
        }
    }

    /**
     * 记录抄送节点审批状态
     * 由于BProcessApprovalRecordServiceImpl.recordNodeApprovalStatus是private方法，
     * 这里我们直接调用processNodeApprovalRecordService来记录状态
     * 
     * @param approvalRecord 审批记录
     * @param operateDTO 操作DTO
     * @param busNodeApprovalStatus 业务节点审批状态
     */
    private void recordNodeApprovalStatusForCc(BProcessApprovalRecord approvalRecord, 
                                             ProcessApprovalOperateDTO operateDTO, 
                                             BusNodeApprovalStatusEnum busNodeApprovalStatus) {
        try {
            // 获取当前节点信息
            String currentActivityId = operateDTO.getTaskId();
            String nodeName = "抄送节点";
            
            // 解析钉钉节点ID（从BPMN节点ID中提取）
            String dingTalkNodeId = extractDingTalkNodeIdFromBpmn(currentActivityId);
            
            // 转换审批状态
            com.sf.form.model.enums.NodeApprovalRecordStatusEnum nodeApprovalStatus = 
                convertToNodeApprovalStatus(busNodeApprovalStatus);
            
            // 获取审批人信息（抄送节点使用系统用户）
            String approverId = "SYSTEM";
            String approverName = "系统";
            
            // 记录节点审批状态
            processNodeApprovalRecordService.recordNodeApproval(
                approvalRecord.getProcessInstanceId(),
                currentActivityId,
                dingTalkNodeId,
                nodeName,
                "NOTIFIER_TASK",
                nodeApprovalStatus,
                approverId,
                approverName,
                operateDTO.getComment()
            );
            
            log.info("抄送节点审批状态记录成功 - 流程实例ID: {}, 节点ID: {}, 审批状态: {}", 
                    approvalRecord.getProcessInstanceId(), currentActivityId, nodeApprovalStatus.getStatus());
                    
        } catch (Exception e) {
            log.warn("记录抄送节点审批状态失败，流程实例ID：{}", approvalRecord.getProcessInstanceId(), e);
        }
    }

    /**
     * 从BPMN节点ID中提取钉钉节点ID
     */
    private String extractDingTalkNodeIdFromBpmn(String bpmnNodeId) {
        if (bpmnNodeId == null) {
            return null;
        }
        
        // 移除前缀，提取原始节点ID
        String[] prefixes = {"UserTask_", "ServiceTask_", "Gateway_", "StartEvent_", "Task_", "NotifierTask_"};
        for (String prefix : prefixes) {
            if (bpmnNodeId.startsWith(prefix)) {
                return bpmnNodeId.substring(prefix.length());
            }
        }
        
        return bpmnNodeId;
    }

    /**
     * 转换业务节点审批状态为节点审批状态
     */
    private com.sf.form.model.enums.NodeApprovalRecordStatusEnum convertToNodeApprovalStatus(BusNodeApprovalStatusEnum busNodeApprovalStatus) {
        if (busNodeApprovalStatus == null) {
            return com.sf.form.model.enums.NodeApprovalRecordStatusEnum.PENDING;
        }
        
        switch (busNodeApprovalStatus) {
            case APPROVED:
                return com.sf.form.model.enums.NodeApprovalRecordStatusEnum.APPROVED;
            case REJECTED:
            case AUTO_REJECTED:
                return com.sf.form.model.enums.NodeApprovalRecordStatusEnum.REJECTED;
            case CANCELLED:
            case ROLLBACK:
                return com.sf.form.model.enums.NodeApprovalRecordStatusEnum.SKIPPED;
            default:
                return com.sf.form.model.enums.NodeApprovalRecordStatusEnum.PENDING;
        }
    }
} 