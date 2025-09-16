package com.sf.form.listener;

import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.model.vo.ProcessVersionVO;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IBProcessVersionService;
import com.sf.form.service.ProcessCardMessageService;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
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
    private final IBProcessDefinitionService processDefinitionService;
    private final IBProcessVersionService processVersionService;
    private final ProcessCardMessageService cardMessageService;

    /**
     * 处理任务创建事件
     * 当审批任务送达时触发
     */
    public void handleTaskCreated(String processInstanceId, String taskId, String taskName, String assignee, String deploymentId, String processDefinitionId) {
        log.info("任务创建，任务ID：{}，任务名称：{}，分配人：{}，部署ID：{}，流程定义ID：{}", 
            taskId, taskName, assignee, deploymentId, processDefinitionId);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 优先使用deploymentId获取具体的流程版本
            ProcessVersionVO processVersion = null;
            if (deploymentId != null && !deploymentId.trim().isEmpty()) {
                processVersion = processVersionService.getProcessVersionByDeploymentId(deploymentId);
                if (processVersion != null) {
                    log.info("通过部署ID获取到具体流程版本，版本ID：{}，版本号：{}", 
                        processVersion.getId(), processVersion.getVersion());
                }
            }

            // 3. 如果无法通过deploymentId获取版本，则使用业务ID和类型获取最新版本
            ProcessConfigInfo processConfig;
            if (processVersion != null) {
                // 使用具体版本构建ProcessConfigInfo
                processConfig = buildProcessConfigFromVersion(processVersion);
            } else {
                // 回退到原有逻辑
                processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                    approvalRecord.getRefId(), 
                    approvalRecord.getBusType().getType()
                );
            }
            
            if (processConfig == null) {
                log.warn("未找到对应的流程配置，业务ID：{}，业务类型：{}", 
                    approvalRecord.getRefId(), approvalRecord.getBusType());
                return;
            }

            // 3. 更新当前负责人信息
            String currentAssigneeJson = buildAssigneeJson(assignee, taskName);
            approvalRecordService.updateProcessInfo(processInstanceId, taskName, currentAssigneeJson, null);
            
            // 4. 发送任务通知卡片
            List<Long> receiverUserIds = determineReceivers(approvalRecord, assignee, "TASK_CREATED");
            cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, "TASK_CREATED");
            
            // 5. 创建钉钉待办（如果有分配人）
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
    public void handleTaskCompleted(String processInstanceId, String taskId, String taskName, String assignee, String outcome, String deploymentId, String processDefinitionId) {
        log.info("任务完成，任务ID：{}，任务名称：{}，完成人：{}，结果：{}，部署ID：{}，流程定义ID：{}", 
            taskId, taskName, assignee, outcome, deploymentId, processDefinitionId);

        try {
            // 1. 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 2. 优先使用deploymentId获取具体的流程版本
            ProcessVersionVO processVersion = null;
            if (deploymentId != null && !deploymentId.trim().isEmpty()) {
                processVersion = processVersionService.getProcessVersionByDeploymentId(deploymentId);
                if (processVersion != null) {
                    log.info("通过部署ID获取到具体流程版本，版本ID：{}，版本号：{}", 
                        processVersion.getId(), processVersion.getVersion());
                }
            }

            // 3. 如果无法通过deploymentId获取版本，则使用业务ID和类型获取最新版本
            ProcessConfigInfo processConfig;
            if (processVersion != null) {
                // 使用具体版本构建ProcessConfigInfo
                processConfig = buildProcessConfigFromVersion(processVersion);
            } else {
                // 回退到原有逻辑
                processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                    approvalRecord.getRefId(), 
                    approvalRecord.getBusType().getType()
                );
            }
            
            if (processConfig == null) {
                log.warn("未找到对应的流程配置，业务ID：{}，业务类型：{}", 
                    approvalRecord.getRefId(), approvalRecord.getBusType());
                return;
            }

            // 3. 更新历史审批人信息（追加形式）
            String historicalAssigneeJson = buildHistoricalAssigneeJson(assignee, taskName, outcome);
            approvalRecordService.updateProcessInfo(processInstanceId, null, null, historicalAssigneeJson);
            
            // 4. 发送任务完成通知卡片
            List<Long> receiverUserIds = determineReceivers(approvalRecord, assignee, "TASK_COMPLETED");
            cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, "TASK_COMPLETED");
            
            // 5. 完成钉钉待办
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

            // 2. 获取流程配置（使用新的版本逻辑）
            ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                approvalRecord.getRefId(), 
                approvalRecord.getBusType().getType()
            );
            if (processConfig == null) {
                log.warn("未找到对应的流程配置，业务ID：{}，业务类型：{}", 
                    approvalRecord.getRefId(), approvalRecord.getBusType());
                return;
            }

            // 3. 更新当前负责人信息
            String currentAssigneeJson = buildAssigneeJson(newAssignee, taskName);
            approvalRecordService.updateProcessInfo(processInstanceId, taskName, currentAssigneeJson, null);
            
            // 4. 发送任务分配变更通知卡片
            List<Long> receiverUserIds = determineReceivers(approvalRecord, newAssignee, "TASK_ASSIGNMENT");
            cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, "TASK_ASSIGNMENT");
            
            // 5. 重新创建钉钉待办给新分配人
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

            // 2. 获取流程配置（使用新的版本逻辑）
            ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                approvalRecord.getRefId(), 
                approvalRecord.getBusType().getType()
            );
            if (processConfig == null) {
                log.warn("未找到对应的流程配置，业务ID：{}，业务类型：{}", 
                    approvalRecord.getRefId(), approvalRecord.getBusType());
                return;
            }

            // 3. 发送任务删除通知卡片
            List<Long> receiverUserIds = determineReceivers(approvalRecord, assignee, "TASK_DELETED");
            cardMessageService.sendTaskNotificationCard(approvalRecord, processConfig, receiverUserIds, taskId, taskName, "TASK_DELETED");
            
            // 4. 取消钉钉待办
            if (assignee != null && !assignee.trim().isEmpty()) {
                cancelDingTalkTodo(taskId, Long.valueOf(assignee));
            }

        } catch (Exception e) {
            log.error("处理任务删除事件失败，任务ID：{}", taskId, e);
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

    /**
     * 从ProcessVersionVO构建ProcessConfigInfo
     */
    private ProcessConfigInfo buildProcessConfigFromVersion(ProcessVersionVO processVersion) {
        if (processVersion == null) {
            return null;
        }
        
        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        
        // 设置流程定义信息
        com.sf.form.model.entity.BProcessDefinition processDefinition = new com.sf.form.model.entity.BProcessDefinition();
        processDefinition.setId(processVersion.getProcessDefinitionId());
        processDefinition.setBusId(processVersion.getBusId());
        processDefinition.setBusType(processVersion.getBusType());
        processConfig.setProcessDefinition(processDefinition);
        
        // 设置最新已发布版本信息
        processConfig.setLatestPublishedVersion(processVersion);
        
        // 设置其他信息
        processConfig.setHasPublishedVersion(true);
        processConfig.setProcessDefinitionKey("process_" + processVersion.getBusId() + "_" + processVersion.getBusType());
        processConfig.setBpmnXml(processVersion.getConvertedXml());
        processConfig.setProcessJson(processVersion.getProcessJson());
        
        return processConfig;
    }

    /**
     * 构建当前负责人JSON信息
     */
    private String buildAssigneeJson(String assignee, String taskName) {
        if (assignee == null || assignee.trim().isEmpty()) {
            return null;
        }
        
        try {
            Map<String, Object> assigneeInfo = new HashMap<>();
            assigneeInfo.put("userId", Long.valueOf(assignee));
            assigneeInfo.put("taskName", taskName);
            assigneeInfo.put("assignTime", LocalDateTime.now());
            
            return JSONUtil.toJsonStr(assigneeInfo);
        } catch (Exception e) {
            log.warn("构建负责人信息失败，分配人：{}，任务名称：{}", assignee, taskName, e);
            return null;
        }
    }

    /**
     * 构建历史审批人JSON信息（追加形式）
     */
    private String buildHistoricalAssigneeJson(String assignee, String taskName, String outcome) {
        if (assignee == null || assignee.trim().isEmpty()) {
            return null;
        }
        
        try {
            Map<String, Object> historicalInfo = new HashMap<>();
            historicalInfo.put("userId", Long.valueOf(assignee));
            historicalInfo.put("taskName", taskName);
            historicalInfo.put("outcome", outcome);
            historicalInfo.put("completeTime", LocalDateTime.now());
            
            return JSONUtil.toJsonStr(historicalInfo);
        } catch (Exception e) {
            log.warn("构建历史审批人信息失败，分配人：{}，任务名称：{}，结果：{}", assignee, taskName, outcome, e);
            return null;
        }
    }
}