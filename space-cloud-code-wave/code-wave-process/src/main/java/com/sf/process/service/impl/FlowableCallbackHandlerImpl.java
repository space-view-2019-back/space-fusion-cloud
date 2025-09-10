package com.sf.process.service.impl;

import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.service.IBProcessApprovalRecordService;
import com.sf.process.service.IFlowableCallbackHandler;
import com.sf.process.listener.ProcessTaskListener;
import com.sf.process.listener.ProcessExecutionListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


/**
 * Flowable回调处理器实现类
 * 处理Flowable流程引擎的各种事件回调
 *
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FlowableCallbackHandlerImpl implements IFlowableCallbackHandler {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final ProcessTaskListener processTaskListener;
    private final ProcessExecutionListener processExecutionListener;

    @Override
    public void onProcessStarted(String processInstanceId, String businessKey) {
        log.info("流程启动回调，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        try {
            // 更新审批记录状态为进行中
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
            
            // 实现流程启动后续逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 调用执行监听器处理流程启动
                processExecutionListener.handleProcessStart(processInstanceId, businessKey);
                
                log.info("流程启动后续处理完成，审批记录ID：{}", approvalRecord.getId());
            } else {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
            }
            
        } catch (Exception e) {
            log.error("处理流程启动回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onTaskCreated(String processInstanceId, String taskId, String taskName, String assignee) {
        log.info("任务创建回调，流程实例ID：{}，任务ID：{}，任务名称：{}，分配人：{}", 
                processInstanceId, taskId, taskName, assignee);
        
        try {
            // 实现任务创建回调逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 调用任务监听器处理任务创建
                processTaskListener.handleTaskCreated(processInstanceId, taskId, taskName, assignee);
                
            } else {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
            }
            
        } catch (Exception e) {
            log.error("处理任务创建回调失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void onTaskCompleted(String processInstanceId, String taskId, String taskName, String assignee, String outcome) {
        log.info("任务完成回调，流程实例ID：{}，任务ID：{}，任务名称：{}，完成人：{}，结果：{}", 
                processInstanceId, taskId, taskName, assignee, outcome);
        
        try {
            // 实现任务完成回调逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 调用任务监听器处理任务完成
                processTaskListener.handleTaskCompleted(processInstanceId, taskId, taskName, assignee, outcome);
                    
            } else {
                log.warn("未找到对应的审批记录，流程实例ID：{}", processInstanceId);
            }
            
        } catch (Exception e) {
            log.error("处理任务完成回调失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void onProcessCompleted(String processInstanceId, String businessKey, String endState) {
        log.info("流程完成回调，流程实例ID：{}，业务键：{}，结束状态：{}", 
                processInstanceId, businessKey, endState);
        
        try {
            // 根据结束状态更新审批记录状态
            ProcessApprovalStatusEnum finalStatus = "APPROVED".equals(endState) ? 
                    ProcessApprovalStatusEnum.COMPLETED : ProcessApprovalStatusEnum.REJECTED;
            
            updateApprovalStatus(processInstanceId, finalStatus, null);
            
            // 实现流程完成回调逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 调用执行监听器处理流程结束
                processExecutionListener.handleProcessEnd(processInstanceId, businessKey, endState);
                
                log.info("流程完成处理完毕，审批记录ID：{}，最终状态：{}", approvalRecord.getId(), finalStatus);
            }
            
        } catch (Exception e) {
            log.error("处理流程完成回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onProcessCancelled(String processInstanceId, String businessKey, String reason) {
        log.info("流程取消回调，流程实例ID：{}，业务键：{}，取消原因：{}", 
                processInstanceId, businessKey, reason);
        
        try {
            // 更新审批记录状态为已撤销
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.CANCELLED, null);
            
            // 实现流程取消回调逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 调用执行监听器处理流程取消
                processExecutionListener.handleProcessEnd(processInstanceId, businessKey, "CANCELLED");
                
                log.info("流程取消处理完毕，审批记录ID：{}，取消原因：{}", approvalRecord.getId(), reason);
            }
            
        } catch (Exception e) {
            log.error("处理流程取消回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onProcessSuspended(String processInstanceId, String businessKey) {
        log.info("流程暂停回调，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        try {
            // 更新审批记录状态为已暂停
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.SUSPENDED, null);
            
            // TODO: 实现流程暂停回调逻辑
            // 1. 发送暂停通知
            // 2. 暂停相关待办事项
            // 3. 记录暂停时间和原因
            
        } catch (Exception e) {
            log.error("处理流程暂停回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onProcessResumed(String processInstanceId, String businessKey) {
        log.info("流程恢复回调，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        try {
            // 更新审批记录状态为进行中
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
            
            // TODO: 实现流程恢复回调逻辑
            // 1. 发送恢复通知
            // 2. 恢复相关待办事项
            // 3. 重新激活超时提醒
            
        } catch (Exception e) {
            log.error("处理流程恢复回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onProcessError(String processInstanceId, String businessKey, String errorMessage, Throwable exception) {
        log.error("流程异常回调，流程实例ID：{}，业务键：{}，错误信息：{}", 
                processInstanceId, businessKey, errorMessage, exception);
        
        try {
            // 更新审批记录状态为异常终止
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.TERMINATED, null);
            
            // TODO: 实现流程异常回调逻辑
            // 1. 发送异常通知给管理员
            // 2. 记录异常详情
            // 3. 清理相关资源
            // 4. 触发异常处理流程
            
        } catch (Exception e) {
            log.error("处理流程异常回调失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    @Override
    public void onTaskTimeout(String processInstanceId, String taskId, String assignee, Long timeoutMinutes) {
        log.warn("任务超时回调，流程实例ID：{}，任务ID：{}，分配人：{}，超时时间：{}分钟", 
                processInstanceId, taskId, assignee, timeoutMinutes);
        
        try {
            // TODO: 实现任务超时回调逻辑
            // 1. 发送超时警告通知
            // 2. 通知管理员
            // 3. 触发升级处理机制
            // 4. 记录超时日志
            
        } catch (Exception e) {
            log.error("处理任务超时回调失败，任务ID：{}", taskId, e);
        }
    }

    @Override
    public void updateApprovalStatus(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId) {
        log.info("更新审批状态，流程实例ID：{}，新状态：{}，操作人ID：{}", 
                processInstanceId, status, operatorId);
        
        try {
            // 调用业务服务更新审批记录状态
            approvalRecordService.updateStatusByProcessInstanceId(processInstanceId, status, operatorId);
            
        } catch (Exception e) {
            log.error("更新审批状态失败，流程实例ID：{}，状态：{}", processInstanceId, status, e);
            throw new RuntimeException("更新审批状态失败", e);
        }
    }


    /**
     * 获取审批记录通过流程实例ID
     */
    private BProcessApprovalRecord getApprovalRecordByProcessInstanceId(String processInstanceId) {
        try {
            return approvalRecordService.getByProcessInstanceId(processInstanceId);
        } catch (Exception e) {
            log.error("获取审批记录失败，流程实例ID：{}", processInstanceId, e);
            return null;
        }
    }
    
     
     
     
} 