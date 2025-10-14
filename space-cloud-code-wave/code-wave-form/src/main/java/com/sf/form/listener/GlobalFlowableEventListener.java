package com.sf.form.listener;

import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.common.engine.api.delegate.event.FlowableEvent;
import org.flowable.common.engine.api.delegate.event.FlowableEventListener;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Flowable 全局事件监听器
 * 监听所有 Flowable 引擎事件，包括任务事件和执行事件
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GlobalFlowableEventListener implements FlowableEventListener {

    private final ProcessTaskListener processTaskListener;
    private final ProcessExecutionListener processExecutionListener;
    private final RepositoryService repositoryService;
    private final RuntimeService runtimeService;
    private final NotificationService notificationService;
    private final IBProcessApprovalRecordService approvalRecordService;

    /**
     * Flowable 全局事件监听器核心方法
     * 监听并处理 Flowable 引擎产生的所有事件，包括任务事件、流程实例事件和活动事件
     * 
     * 支持的事件类型包括：
     * 
     * 任务相关事件：
     * - TASK_CREATED: 任务创建事件，当流程引擎创建新任务时触发
     * - TASK_COMPLETED: 任务完成事件，当用户完成任务时触发
     * - TASK_ASSIGNED: 任务分配事件，当任务被分配给用户时触发
     * - TASK_OWNER_CHANGED: 任务所有者变更事件，当任务所有者发生变化时触发
     * - TASK_DELEGATION_CHANGED: 任务委派变更事件，当任务委派关系发生变化时触发
     * - TASK_DELETED: 任务删除事件，当任务被删除时触发
     * 
     * 流程实例相关事件：
     * - PROCESS_INSTANCE_STARTED: 流程实例启动事件，当流程实例开始执行时触发
     * - PROCESS_INSTANCE_COMPLETED: 流程实例完成事件，当流程实例正常完成时触发
     * - PROCESS_INSTANCE_CANCELLED: 流程实例取消事件，当流程实例被取消时触发
     * 
     * 活动相关事件：
     * - ACTIVITY_STARTED: 活动开始事件，当流程中的活动节点开始执行时触发
     * - ACTIVITY_COMPLETED: 活动完成事件，当流程中的活动节点完成执行时触发
     * - ACTIVITY_CANCELLED: 活动取消事件，当流程中的活动节点被取消时触发
     * 
     * @param event Flowable 引擎事件对象，包含事件类型和相关数据
     */
    @Override
    public void onEvent(FlowableEvent event) {
        try {
            // 改为 info 级别，确保能看到事件
            log.info("收到 Flowable 事件：{}", event.getType());
            log.info("事件类：{}", event.getClass().getName());
            
            // 根据事件类型分发处理
            String eventType = event.getType().toString();
            log.info("事件类型字符串：{}", eventType);
            
            if ("TASK_CREATED".equals(eventType)) {
                // 任务创建事件：新任务被创建时触发
                log.info("=== 处理任务创建事件 ===");
                handleTaskCreated(event);
            } else if ("TASK_COMPLETED".equals(eventType)) {
                // 任务完成事件：用户完成任务时触发
                log.info("=== 处理任务完成事件 ===");
                handleTaskCompleted(event);
            } else if ("TASK_ASSIGNED".equals(eventType)) {
                // 任务分配事件：任务被分配给用户时触发
                log.info("=== 处理任务分配事件 ===");
                handleTaskAssigned(event);
            } else if ("TASK_OWNER_CHANGED".equals(eventType)) {
                // 任务所有者变更事件：任务所有者发生变化时触发
                log.info("=== 处理任务所有者变更事件 ===");
                handleTaskOwnerChanged(event);
            } else if ("TASK_DELEGATION_CHANGED".equals(eventType)) {
                // 任务委派变更事件：任务委派关系发生变化时触发
                log.info("=== 处理任务委派变更事件 ===");
                handleTaskDelegationChanged(event);
            } else if ("TASK_DELETED".equals(eventType)) {
                // 任务删除事件：任务被删除时触发
                log.info("=== 处理任务删除事件 ===");
                handleTaskDeleted(event);
            } else if ("PROCESS_INSTANCE_STARTED".equals(eventType)) {
                // 流程实例启动事件：流程实例开始执行时触发
                log.info("=== 处理流程实例启动事件 ===");
                handleProcessInstanceStarted(event);
            } else if ("PROCESS_INSTANCE_COMPLETED".equals(eventType)) {
                // 流程实例完成事件：流程实例正常完成时触发
                log.info("=== 处理流程实例完成事件 ===");
                handleProcessInstanceCompleted(event);
            } else if ("PROCESS_INSTANCE_CANCELLED".equals(eventType)) {
                // 流程实例取消事件：流程实例被取消时触发
                log.info("=== 处理流程实例取消事件 ===");
                handleProcessInstanceCancelled(event);
            } else if ("ACTIVITY_STARTED".equals(eventType)) {
                // 活动开始事件：流程中的活动节点开始执行时触发
                log.info("=== 处理活动开始事件 ===");
                handleActivityStarted(event);
            } else if ("ACTIVITY_COMPLETED".equals(eventType)) {
                // 活动完成事件：流程中的活动节点完成执行时触发，检查是否为抄送节点
                log.info("=== 处理活动完成事件 ===");
                handleActivityCompleted(event);
            } else if ("ACTIVITY_CANCELLED".equals(eventType)) {
                // 活动取消事件：流程中的活动节点被取消时触发
                log.info("=== 处理活动取消事件 ===");
                handleActivityCancelled(event);
            } else {
                log.info("未处理的事件类型：{}", eventType);
            }
            
        } catch (Exception e) {
            log.error("处理 Flowable 事件失败，事件类型：{}", event.getType(), e);
        }
    }

    @Override
    public boolean isFailOnException() {
        // 返回 false，确保监听器异常不会影响流程执行
        return false;
    }

    @Override
    public boolean isFireOnTransactionLifecycleEvent() {
        // 返回 false，不监听事务生命周期事件
        return false;
    }

    @Override
    public String getOnTransaction() {
        // 返回 null，不监听特定事务事件
        return null;
    }


    /**
     * 处理任务创建事件
     */
    private void handleTaskCreated(FlowableEvent event) {
        log.info("=== 任务创建事件处理开始 ===");
        log.info("事件对象：{}", event);
        log.info("事件类型：{}", event.getType());
        
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务创建事件详情：");
        log.info("  - 任务ID：{}", taskId);
        log.info("  - 任务名称：{}", taskName);
        log.info("  - 分配人：{}", assignee);
        log.info("  - 流程实例ID：{}", processInstanceId);
        log.info("  - 流程定义ID：{}", processDefinitionId);
        log.info("  - 业务键：{}", businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        log.info("  - 部署ID：{}", deploymentId);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务创建事件处理");
                return;
            }
            
            processTaskListener.handleTaskCreated(processInstanceId, taskId, taskName, assignee, deploymentId, processDefinitionId);
            log.info("任务创建事件处理完成");
        } catch (Exception e) {
            log.error("处理任务创建事件失败", e);
        }
    }

    /**
     * 处理任务完成事件
     */
    private void handleTaskCompleted(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务完成事件，任务ID：{}，任务名称：{}，完成人：{}，业务键：{}", taskId, taskName, assignee, businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        
        // 获取任务结果（从流程变量中获取）
        String outcome = getTaskOutcome(processInstanceId, taskId);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务完成事件处理");
                return;
            }
            
            processTaskListener.handleTaskCompleted(processInstanceId, taskId, taskName, assignee, outcome, deploymentId, processDefinitionId);
        } catch (Exception e) {
            log.error("处理任务完成事件失败", e);
        }
    }

    /**
     * 处理任务分配事件
     */
    private void handleTaskAssigned(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务分配事件，任务ID：{}，任务名称：{}，分配人：{}，业务键：{}", taskId, taskName, assignee, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务分配事件处理");
                return;
            }
            
            processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
        } catch (Exception e) {
            log.error("处理任务分配事件失败", e);
        }
    }

    /**
     * 处理任务所有者变更事件
     */
    private void handleTaskOwnerChanged(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务所有者变更事件，任务ID：{}，任务名称：{}，新所有者：{}，业务键：{}", taskId, taskName, assignee, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务所有者变更事件处理");
                return;
            }
            
            processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
        } catch (Exception e) {
            log.error("处理任务所有者变更事件失败", e);
        }
    }

    /**
     * 处理任务委派变更事件
     */
    private void handleTaskDelegationChanged(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务委派变更事件，任务ID：{}，任务名称：{}，委派人：{}，业务键：{}", taskId, taskName, assignee, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务委派变更事件处理");
                return;
            }
            
            processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
        } catch (Exception e) {
            log.error("处理任务委派变更事件失败", e);
        }
    }

    /**
     * 处理任务删除事件
     */
    private void handleTaskDeleted(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("任务删除事件，任务ID：{}，任务名称：{}，原分配人：{}，业务键：{}", taskId, taskName, assignee, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过任务删除事件处理");
                return;
            }
            
            processTaskListener.handleTaskDelete(processInstanceId, taskId, taskName, assignee);
        } catch (Exception e) {
            log.error("处理任务删除事件失败", e);
        }
    }

    /**
     * 处理流程实例启动事件
     */
    private void handleProcessInstanceStarted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        
        log.info("流程实例启动事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        
        processExecutionListener.handleProcessStart(processInstanceId, businessKey, deploymentId, processDefinitionId);
    }

    /**
     * 处理流程实例完成事件
     */
    private void handleProcessInstanceCompleted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        
        log.info("流程实例完成事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        
        processExecutionListener.handleProcessEnd(processInstanceId, businessKey, "COMPLETED", deploymentId, processDefinitionId);
    }

    /**
     * 处理流程实例取消事件
     */
    private void handleProcessInstanceCancelled(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        
        log.info("流程实例取消事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        
        processExecutionListener.handleProcessEnd(processInstanceId, businessKey, "CANCELLED", deploymentId, processDefinitionId);
    }

    /**
     * 处理活动开始事件
     */
    private void handleActivityStarted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        String processDefinitionId = getEventProperty(event, "processDefinitionId", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("活动开始事件，流程实例ID：{}，活动ID：{}，活动名称：{}，业务键：{}", processInstanceId, activityId, activityName, businessKey);
        
        // 获取deploymentId
        String deploymentId = getDeploymentIdByProcessDefinitionId(processDefinitionId);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过活动开始事件处理");
                return;
            }
            
            processExecutionListener.handleActivityTake(approvalRecord, processInstanceId, activityId, activityName, deploymentId, processDefinitionId);
        } catch (Exception e) {
            log.error("处理活动开始事件失败", e);
        }
    }

    /**
     * 处理活动完成事件
     * 检查是否为抄送节点，如果是则触发抄送通知
     */
    private void handleActivityCompleted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("活动完成事件，流程实例ID：{}，活动ID：{}，活动名称：{}，业务键：{}", processInstanceId, activityId, activityName, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过活动完成事件处理");
                return;
            }
            
            // 检查是否为抄送节点
            if (isCcActivity(activityId, activityName)) {
                log.info("检测到抄送节点完成，触发抄送通知，活动ID：{}，活动名称：{}", activityId, activityName);
                handleCcNotification(processInstanceId, activityId, activityName);
            } else {
                // 活动完成通常不需要特殊处理，除非有特殊业务需求
                log.debug("活动完成，活动ID：{}", activityId);
            }
        } catch (Exception e) {
            log.error("处理活动完成事件失败，活动ID：{}", activityId, e);
        }
    }

    /**
     * 处理活动取消事件
     */
    private void handleActivityCancelled(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        String businessKey = getEventProperty(event, "businessKey", String.class);
        
        log.info("活动取消事件，流程实例ID：{}，活动ID：{}，活动名称：{}，业务键：{}", processInstanceId, activityId, activityName, businessKey);
        
        try {
            // 使用统一的审批记录获取方法
            BProcessApprovalRecord approvalRecord = getApprovalRecord(processInstanceId, businessKey);
            if (approvalRecord == null) {
                log.warn("未找到审批记录，跳过活动取消事件处理");
                return;
            }
            
            // 活动取消通常不需要特殊处理，除非有特殊业务需求
            log.debug("活动取消，活动ID：{}", activityId);
        } catch (Exception e) {
            log.error("处理活动取消事件失败", e);
        }
    }

    /**
     * 获取事件属性
     * 通过反射获取事件对象的属性值
     */
    @SuppressWarnings("unchecked")
    private <T> T getEventProperty(FlowableEvent event, String propertyName, Class<T> propertyType) {
        try {
            // 尝试通过反射获取属性
            java.lang.reflect.Method method = event.getClass().getMethod("get" + 
                propertyName.substring(0, 1).toUpperCase() + propertyName.substring(1));
            Object value = method.invoke(event);
            return (T) value;
        } catch (Exception e) {
            log.debug("无法获取事件属性 {}，使用默认值", propertyName);
            return null;
        }
    }

    /**
     * 获取任务结果
     * 从流程变量中获取任务的执行结果
     */
    private String getTaskOutcome(String processInstanceId, String taskId) {
        try {
            // TODO: 从流程变量中获取任务结果
            // 这里需要根据具体的业务逻辑来实现
            // 可能需要查询流程变量表或通过其他方式获取
            return "APPROVED"; // 默认返回通过
        } catch (Exception e) {
            log.warn("获取任务结果失败，任务ID：{}", taskId, e);
            return "UNKNOWN";
        }
    }

    /**
     * 根据流程定义ID获取部署ID
     * 通过RepositoryService查询ProcessDefinition获取deploymentId
     */
    private String getDeploymentIdByProcessDefinitionId(String processDefinitionId) {
        try {
            if (processDefinitionId == null || processDefinitionId.trim().isEmpty()) {
                log.debug("流程定义ID为空，无法获取部署ID");
                return null;
            }
            
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(processDefinitionId)
                    .singleResult();
            
            if (processDefinition != null) {
                String deploymentId = processDefinition.getDeploymentId();
                log.debug("获取到部署ID：{}，流程定义ID：{}", deploymentId, processDefinitionId);
                return deploymentId;
            } else {
                log.warn("未找到流程定义，流程定义ID：{}", processDefinitionId);
                return null;
            }
        } catch (Exception e) {
            log.error("获取部署ID失败，流程定义ID：{}", processDefinitionId, e);
            return null;
        }
    }

    /**
     * 判断是否为抄送节点
     * 根据活动ID和活动名称判断是否为抄送相关的节点
     * 
     * @param activityId 活动ID
     * @param activityName 活动名称
     * @return 是否为抄送节点
     */
    private boolean isCcActivity(String activityId, String activityName) {
        if (activityId == null && activityName == null) {
            return false;
        }
        
        // 根据活动ID判断
        if (activityId != null) {
            String lowerActivityId = activityId.toLowerCase();
            if (lowerActivityId.contains("cc") || 
                lowerActivityId.contains("copy") || 
                lowerActivityId.contains("抄送") ||
                lowerActivityId.contains("notification") ||
                lowerActivityId.contains("notify")) {
                return true;
            }
        }
        
        // 根据活动名称判断
        if (activityName != null) {
            String lowerActivityName = activityName.toLowerCase();
            if (lowerActivityName.contains("抄送") || 
                lowerActivityName.contains("通知") ||
                lowerActivityName.contains("cc") ||
                lowerActivityName.contains("copy") ||
                lowerActivityName.contains("notification") ||
                lowerActivityName.contains("notify")) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * 处理抄送通知
     * 当检测到抄送节点完成时，触发抄送通知逻辑
     * 
     * @param processInstanceId 流程实例ID
     * @param activityId 活动ID
     * @param activityName 活动名称
     */
    private void handleCcNotification(String processInstanceId, String activityId, String activityName) {
        try {
            log.info("开始处理抄送通知，流程实例ID：{}，活动ID：{}，活动名称：{}", 
                    processInstanceId, activityId, activityName);
            
            // 获取审批记录
            BProcessApprovalRecord approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
            if (approvalRecord == null) {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
                return;
            }

            // 验证审批记录是否有卡片数据
            if (approvalRecord.getCardDataInfo() == null || approvalRecord.getCardDataInfo().trim().isEmpty()) {
                log.warn("审批记录缺少卡片数据，审批记录ID：{}", approvalRecord.getId());
                return;
            }

            // 获取抄送接收人列表
            List<Long> ccReceivers = getCcReceiversFromActivity(activityId, activityName);
            if (ccReceivers.isEmpty()) {
                log.warn("没有找到抄送接收人，跳过抄送通知，活动ID：{}", activityId);
                return;
            }

            // 发送抄送通知
            notificationService.sendCcNotification(approvalRecord, ccReceivers, null);
            
            log.info("抄送通知处理完成，流程实例ID：{}，抄送人数：{}", processInstanceId, ccReceivers.size());
            
        } catch (Exception e) {
            log.error("处理抄送通知失败，流程实例ID：{}，活动ID：{}", processInstanceId, activityId, e);
        }
    }

    /**
     * 从活动信息中获取抄送接收人
     * 根据活动ID和活动名称解析抄送接收人列表
     * 
     * @param activityId 活动ID
     * @param activityName 活动名称
     * @return 抄送接收人ID列表
     */
    private List<Long> getCcReceiversFromActivity(String activityId, String activityName) {
        List<Long> ccReceivers = new ArrayList<>();
        
        try {
            // 从活动ID中提取用户ID（如果活动ID包含用户信息）
            if (activityId != null) {
                // 示例：cc_123_456 或 cc_user_123
                if (activityId.contains("cc_") || activityId.contains("_cc_")) {
                    String[] parts = activityId.split("_");
                    for (String part : parts) {
                        if (part.matches("\\d+")) {
                            ccReceivers.add(Long.valueOf(part));
                        }
                    }
                }
            }
            
            // 从活动名称中提取用户ID（如果活动名称包含用户信息）
            if (activityName != null && ccReceivers.isEmpty()) {
                // 示例：抄送用户123,456 或 通知用户123
                String[] nameParts = activityName.split("[，,、]");
                for (String part : nameParts) {
                    part = part.trim();
                    // 提取数字部分
                    String numbers = part.replaceAll("[^0-9]", "");
                    if (!numbers.isEmpty()) {
                        try {
                            ccReceivers.add(Long.valueOf(numbers));
                        } catch (NumberFormatException e) {
                            log.debug("无法解析用户ID：{}", numbers);
                        }
                    }
                }
            }
            
            // 如果仍然没有找到接收人，使用默认配置
            if (ccReceivers.isEmpty()) {
                ccReceivers = getDefaultCcReceivers(activityId, activityName);
            }
            
        } catch (Exception e) {
            log.warn("从活动信息获取抄送接收人失败，活动ID：{}，活动名称：{}", activityId, activityName, e);
        }
        
        return ccReceivers;
    }

    /**
     * 从流程变量中获取审批记录ID
     * 
     * @param processInstanceId 流程实例ID
     * @return 审批记录ID，如果获取失败返回null
     */
    private Long getApprovalRecordIdFromVariables(String processInstanceId) {
        try {
            // 通过 RuntimeService 获取流程变量
            Object approvalRecordBusId = runtimeService.getVariable(processInstanceId, "approvalRecordBusId");
            if (approvalRecordBusId != null) {
                return Long.valueOf(approvalRecordBusId.toString());
            }
        } catch (Exception e) {
            log.warn("从流程变量中获取审批记录ID失败，processInstanceId：{}", processInstanceId, e);
        }
        return null;
    }

    /**
     * 获取审批记录的统一方法
     * 优先使用流程变量中的 approvalRecordBusId，processInstanceId 作为兜底，businessKey 作为最后兜底
     * 
     * @param processInstanceId 流程实例ID
     * @param businessKey 业务键
     * @return 审批记录，如果未找到返回null
     */
    private BProcessApprovalRecord getApprovalRecord(String processInstanceId, String businessKey) {
        BProcessApprovalRecord approvalRecord = null;
        
        // 1. 优先从流程变量中获取审批记录ID
        Long approvalRecordId = getApprovalRecordIdFromVariables(processInstanceId);
        if (approvalRecordId != null) {
            approvalRecord = approvalRecordService.getById(approvalRecordId);
            if (approvalRecord != null) {
                log.info("通过流程变量查询到审批记录，ID：{}", approvalRecordId);
                return approvalRecord;
            }
        }
        
        // 2. 如果流程变量查询失败，再通过 processInstanceId 查询（兜底方案）
        approvalRecord = approvalRecordService.getByProcessInstanceId(processInstanceId);
        if (approvalRecord != null) {
            log.info("通过processInstanceId查询到审批记录，processInstanceId：{}", processInstanceId);
            return approvalRecord;
        }
        
        // 3. 最后尝试 businessKey（最后的兜底方案）
        if (businessKey != null && !businessKey.trim().isEmpty()) {
            try {
                Long businessKeyId = Long.valueOf(businessKey);
                approvalRecord = approvalRecordService.getById(businessKeyId);
                if (approvalRecord != null) {
                    log.info("通过businessKey查询到审批记录，ID：{}", businessKeyId);
                    return approvalRecord;
                }
            } catch (NumberFormatException e) {
                log.warn("businessKey格式不正确：{}", businessKey);
            }
        }
        
        log.warn("未找到审批记录，processInstanceId：{}，businessKey：{}", processInstanceId, businessKey);
        return null;
    }

    /**
     * 获取默认抄送接收人
     * 当无法从活动信息中解析出接收人时，使用默认配置
     * 
     * @param activityId 活动ID
     * @param activityName 活动名称
     * @return 默认抄送接收人ID列表
     */
    private List<Long> getDefaultCcReceivers(String activityId, String activityName) {
        List<Long> defaultReceivers = new ArrayList<>();
        
        try {
            // TODO: 根据业务需求配置默认抄送接收人
            // 这里可以根据活动类型、流程类型等配置不同的默认接收人
            
            log.debug("使用默认抄送接收人配置，活动ID：{}，活动名称：{}", activityId, activityName);
            
            // 示例：可以根据活动ID或活动名称匹配不同的默认接收人
            if (activityId != null) {
                if (activityId.contains("manager")) {
                    // 经理级别的抄送
                    // defaultReceivers.add(123L); // 经理用户ID
                } else if (activityId.contains("admin")) {
                    // 管理员级别的抄送
                    // defaultReceivers.add(456L); // 管理员用户ID
                }
            }
            
        } catch (Exception e) {
            log.warn("获取默认抄送接收人失败", e);
        }
        
        return defaultReceivers;
    }
}
