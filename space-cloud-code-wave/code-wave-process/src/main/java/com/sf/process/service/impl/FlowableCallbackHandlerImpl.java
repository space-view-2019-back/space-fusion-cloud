package com.sf.process.service.impl;

import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.service.IBProcessApprovalRecordService;
import com.sf.process.service.IDingTalkNotificationService;
import com.sf.process.service.IFlowableCallbackHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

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
    private final IDingTalkNotificationService dingTalkNotificationService;

    @Override
    public void onProcessStarted(String processInstanceId, String businessKey) {
        log.info("流程启动回调，流程实例ID：{}，业务键：{}", processInstanceId, businessKey);
        
        try {
            // 更新审批记录状态为进行中
            updateApprovalStatus(processInstanceId, ProcessApprovalStatusEnum.IN_PROGRESS, null);
            
            // 实现流程启动后续逻辑
            BProcessApprovalRecord approvalRecord = getApprovalRecordByProcessInstanceId(processInstanceId);
            if (approvalRecord != null) {
                // 1. 通知首个审批人
                notifyFirstApprover(approvalRecord);
                
                // 2. 记录流程启动日志
                logProcessEvent(approvalRecord, "PROCESS_STARTED", "流程已启动");
                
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
                // 1. 发送任务通知给分配人
                sendTaskNotification(approvalRecord, taskId, taskName, assignee, "CREATED");
                
                // 2. 创建钉钉待办事项
                if (assignee != null) {
                    createDingTalkTodo(approvalRecord, taskId, taskName, Long.valueOf(assignee));
                }
                
                // 3. 记录任务创建日志
                logProcessEvent(approvalRecord, "TASK_CREATED", "任务已创建：" + taskName);
                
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
                // 1. 发送任务完成通知
                sendTaskNotification(approvalRecord, taskId, taskName, assignee, "COMPLETED");
                
                // 2. 更新钉钉待办状态
                if (assignee != null) {
                    completeDingTalkTodo(taskId, Long.valueOf(assignee), outcome);
                }
                
                // 3. 记录任务完成日志
                logProcessEvent(approvalRecord, "TASK_COMPLETED", 
                    String.format("任务已完成：%s，结果：%s", taskName, outcome));
                    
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
                // 1. 发送流程完成通知给所有参与者
                Map<String, Object> refInfoMap = parseRefInfo(approvalRecord.getRefInfo());
                dingTalkNotificationService.sendProcessCompleteNotification(approvalRecord, endState);
                
                // 2. 记录流程完成日志
                logProcessEvent(approvalRecord, "PROCESS_COMPLETED", "流程已完成，结果：" + endState);
                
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
            
            // TODO: 实现流程取消回调逻辑
            // 1. 发送取消通知给所有参与者
            // 2. 清理相关待办事项
            // 3. 记录取消原因和时间
            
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
     * 获取业务键对应的审批记录ID
     */
    private Long getApprovalRecordId(String businessKey) {
        try {
            return Long.valueOf(businessKey);
        } catch (NumberFormatException e) {
            log.warn("业务键格式不正确：{}", businessKey);
            return null;
        }
    }

    /**
     * 发送异步通知
     */
    private void sendAsyncNotification(Runnable notificationTask) {
        try {
            // TODO: 使用异步执行器执行通知任务
            // CompletableFuture.runAsync(notificationTask);
            notificationTask.run();
        } catch (Exception e) {
            log.error("发送异步通知失败", e);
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
    
    /**
     * 通知首个审批人
     */
    private void notifyFirstApprover(BProcessApprovalRecord approvalRecord) {
        try {
            // 解析refInfo获取流程数据
            Map<String, Object> refInfoMap = parseRefInfo(approvalRecord.getRefInfo());
            
            // 发送流程启动通知
            dingTalkNotificationService.sendProcessStartNotification(approvalRecord, refInfoMap);
            
            log.info("已通知首个审批人，审批记录ID：{}", approvalRecord.getId());
            
        } catch (Exception e) {
            log.error("通知首个审批人失败，审批记录ID：{}", approvalRecord.getId(), e);
        }
    }
    
    /**
     * 记录流程事件日志
     */
    private void logProcessEvent(BProcessApprovalRecord approvalRecord, String eventType, String eventDescription) {
        try {
            // 这里可以实现事件日志记录功能
            // 1. 记录到数据库的流程日志表
            // 2. 记录到日志文件
            // 3. 发送到监控系统
            
            log.info("流程事件记录 - 审批记录ID：{}，事件类型：{}，描述：{}", 
                    approvalRecord.getId(), eventType, eventDescription);
                    
        } catch (Exception e) {
            log.error("记录流程事件失败，审批记录ID：{}", approvalRecord.getId(), e);
        }
    }
    
    /**
     * 解析refInfo JSON字符串
     */
    private Map<String, Object> parseRefInfo(String refInfoJson) {
        try {
            // 这里可以使用Jackson或其他JSON库解析
            // 暂时返回一个空的Map，实际项目中应该解析JSON
            return new HashMap<>();
        } catch (Exception e) {
            log.error("解析refInfo失败：{}", refInfoJson, e);
            return new HashMap<>();
        }
    }

    /**
     * 记录操作日志
     */
    private void logOperation(String operation, String processInstanceId, String details) {
        // 实现操作日志记录
        try {
            // 这里可以实现详细的操作日志记录
            // 1. 记录到操作日志表
            // 2. 记录操作人、操作时间、操作内容等
            // 3. 可以集成到统一的审计日志系统
            
            log.info("操作记录 - 操作：{}，流程实例ID：{}，详情：{}", operation, processInstanceId, details);
            
            // 可以在这里添加数据库记录逻辑
            // operationLogService.saveLog(operation, processInstanceId, details, getCurrentUserId());
            
        } catch (Exception e) {
                         log.error("记录操作日志失败，操作：{}，流程实例ID：{}", operation, processInstanceId, e);
         }
     }
     
     /**
      * 发送任务通知
      */
     private void sendTaskNotification(BProcessApprovalRecord approvalRecord, String taskId, String taskName, String assignee, String action) {
         try {
             // 解析refInfo获取流程数据
             Map<String, Object> refInfoMap = parseRefInfo(approvalRecord.getRefInfo());
             
             // 根据动作类型发送相应通知
             if ("CREATED".equals(action)) {
                 // 发送任务创建通知
                 log.info("发送任务创建通知，任务ID：{}，分配人：{}", taskId, assignee);
                 // dingTalkNotificationService.sendTaskCreatedNotification(approvalRecord, taskId, taskName, assignee, refInfoMap);
             } else if ("COMPLETED".equals(action)) {
                 // 发送任务完成通知
                 log.info("发送任务完成通知，任务ID：{}，完成人：{}", taskId, assignee);
                 // dingTalkNotificationService.sendTaskCompletedNotification(approvalRecord, taskId, taskName, assignee, refInfoMap);
             }
             
         } catch (Exception e) {
             log.error("发送任务通知失败，任务ID：{}，分配人：{}", taskId, assignee, e);
         }
     }
     
     /**
      * 创建钉钉待办
      */
     private void createDingTalkTodo(BProcessApprovalRecord approvalRecord, String taskId, String taskName, Long assigneeId) {
         try {
             Map<String, Object> taskInfo = new HashMap<>();
             taskInfo.put("taskId", taskId);
             taskInfo.put("taskName", taskName);
             taskInfo.put("processInstanceId", approvalRecord.getProcessInstanceId());
             
             String todoId = dingTalkNotificationService.createDingTalkTodoItem(assigneeId, approvalRecord, taskInfo);
             
             log.info("钉钉待办创建成功，待办ID：{}，任务ID：{}，分配人：{}", todoId, taskId, assigneeId);
             
         } catch (Exception e) {
             log.error("创建钉钉待办失败，任务ID：{}，分配人：{}", taskId, assigneeId, e);
         }
     }
     
     /**
      * 完成钉钉待办
      */
     private void completeDingTalkTodo(String taskId, Long assigneeId, String outcome) {
         try {
             // 这里简化处理，实际项目中应该维护taskId与todoId的映射关系
             String todoId = "todo_" + taskId; // 简化的映射逻辑
             
             dingTalkNotificationService.completeDingTalkTodoItem(todoId, assigneeId, outcome);
             
             log.info("钉钉待办完成成功，待办ID：{}，任务ID：{}，完成人：{}", todoId, taskId, assigneeId);
             
         } catch (Exception e) {
             log.error("完成钉钉待办失败，任务ID：{}，完成人：{}", taskId, assigneeId, e);
         }
     }
} 