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
import org.flowable.common.engine.api.delegate.event.FlowableEvent;
import org.flowable.common.engine.api.delegate.event.FlowableEventListener;
import org.flowable.common.engine.api.delegate.event.FlowableEngineEventType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IRocketMQService rocketMQService;
    private final ProcessTaskListener processTaskListener;
    private final ProcessExecutionListener processExecutionListener;

    @Override
    public void onEvent(FlowableEvent event) {
        try {
            log.debug("收到 Flowable 事件：{}", event.getType());
            
            // 根据事件类型分发处理
            String eventType = event.getType().toString();
            if ("TASK_CREATED".equals(eventType)) {
                handleTaskCreated(event);
            } else if ("TASK_COMPLETED".equals(eventType)) {
                handleTaskCompleted(event);
            } else if ("TASK_ASSIGNED".equals(eventType)) {
                handleTaskAssigned(event);
            } else if ("TASK_OWNER_CHANGED".equals(eventType)) {
                handleTaskOwnerChanged(event);
            } else if ("TASK_DELEGATION_CHANGED".equals(eventType)) {
                handleTaskDelegationChanged(event);
            } else if ("TASK_DELETED".equals(eventType)) {
                handleTaskDeleted(event);
            } else if ("PROCESS_INSTANCE_STARTED".equals(eventType)) {
                handleProcessInstanceStarted(event);
            } else if ("PROCESS_INSTANCE_COMPLETED".equals(eventType)) {
                handleProcessInstanceCompleted(event);
            } else if ("PROCESS_INSTANCE_CANCELLED".equals(eventType)) {
                handleProcessInstanceCancelled(event);
            } else if ("ACTIVITY_STARTED".equals(eventType)) {
                handleActivityStarted(event);
            } else if ("ACTIVITY_COMPLETED".equals(eventType)) {
                handleActivityCompleted(event);
            } else if ("ACTIVITY_CANCELLED".equals(eventType)) {
                handleActivityCancelled(event);
            } else {
                log.debug("未处理的事件类型：{}", eventType);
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
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务创建事件，任务ID：{}，任务名称：{}，分配人：{}", taskId, taskName, assignee);
        
        processTaskListener.handleTaskCreated(processInstanceId, taskId, taskName, assignee);
    }

    /**
     * 处理任务完成事件
     */
    private void handleTaskCompleted(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务完成事件，任务ID：{}，任务名称：{}，完成人：{}", taskId, taskName, assignee);
        
        // 获取任务结果（从流程变量中获取）
        String outcome = getTaskOutcome(processInstanceId, taskId);
        
        processTaskListener.handleTaskCompleted(processInstanceId, taskId, taskName, assignee, outcome);
    }

    /**
     * 处理任务分配事件
     */
    private void handleTaskAssigned(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务分配事件，任务ID：{}，任务名称：{}，分配人：{}", taskId, taskName, assignee);
        
        processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
    }

    /**
     * 处理任务所有者变更事件
     */
    private void handleTaskOwnerChanged(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务所有者变更事件，任务ID：{}，任务名称：{}，新所有者：{}", taskId, taskName, assignee);
        
        processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
    }

    /**
     * 处理任务委派变更事件
     */
    private void handleTaskDelegationChanged(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务委派变更事件，任务ID：{}，任务名称：{}，委派人：{}", taskId, taskName, assignee);
        
        processTaskListener.handleTaskAssignment(processInstanceId, taskId, taskName, assignee, null);
    }

    /**
     * 处理任务删除事件
     */
    private void handleTaskDeleted(FlowableEvent event) {
        String taskId = getEventProperty(event, "taskId", String.class);
        String taskName = getEventProperty(event, "taskName", String.class);
        String assignee = getEventProperty(event, "assignee", String.class);
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        
        log.info("任务删除事件，任务ID：{}，任务名称：{}，原分配人：{}", taskId, taskName, assignee);
        
        processTaskListener.handleTaskDelete(processInstanceId, taskId, taskName, assignee);
    }

    /**
     * 处理流程实例启动事件
     */
    private void handleProcessInstanceStarted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "processBusinessKey", String.class);
        
        log.info("流程实例启动事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        processExecutionListener.handleProcessStart(processInstanceId, businessKey);
    }

    /**
     * 处理流程实例完成事件
     */
    private void handleProcessInstanceCompleted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "processBusinessKey", String.class);
        
        log.info("流程实例完成事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        processExecutionListener.handleProcessEnd(processInstanceId, businessKey, "COMPLETED");
    }

    /**
     * 处理流程实例取消事件
     */
    private void handleProcessInstanceCancelled(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String businessKey = getEventProperty(event, "processBusinessKey", String.class);
        
        log.info("流程实例取消事件，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        processExecutionListener.handleProcessEnd(processInstanceId, businessKey, "CANCELLED");
    }

    /**
     * 处理活动开始事件
     */
    private void handleActivityStarted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        
        log.info("活动开始事件，流程实例ID：{}，活动ID：{}，活动名称：{}", processInstanceId, activityId, activityName);
        
        processExecutionListener.handleActivityTake(processInstanceId, activityId, activityName);
    }

    /**
     * 处理活动完成事件
     */
    private void handleActivityCompleted(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        
        log.info("活动完成事件，流程实例ID：{}，活动ID：{}，活动名称：{}", processInstanceId, activityId, activityName);
        
        // 活动完成通常不需要特殊处理，除非有特殊业务需求
        log.debug("活动完成，活动ID：{}", activityId);
    }

    /**
     * 处理活动取消事件
     */
    private void handleActivityCancelled(FlowableEvent event) {
        String processInstanceId = getEventProperty(event, "processInstanceId", String.class);
        String activityId = getEventProperty(event, "activityId", String.class);
        String activityName = getEventProperty(event, "activityName", String.class);
        
        log.info("活动取消事件，流程实例ID：{}，活动ID：{}，活动名称：{}", processInstanceId, activityId, activityName);
        
        // 活动取消通常不需要特殊处理，除非有特殊业务需求
        log.debug("活动取消，活动ID：{}", activityId);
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
}
