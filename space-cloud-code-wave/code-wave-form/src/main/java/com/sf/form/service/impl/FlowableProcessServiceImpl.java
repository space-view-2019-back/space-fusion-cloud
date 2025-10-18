package com.sf.form.service.impl;

import cn.hutool.json.JSONUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.form.model.entity.BProcessConfig;
import com.sf.form.model.vo.ProcessApprovalVO;
import com.sf.form.enums.BusNodeApprovalStatusEnum;
import com.sf.form.service.IBProcessConfigService;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IFlowableProcessService;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.Process;
import org.flowable.engine.HistoryService;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.Execution;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Flowable流程服务实现类
 * 与Flowable流程引擎交互的具体实现
 *
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FlowableProcessServiceImpl implements IFlowableProcessService {

    private final IBProcessConfigService processConfigService;
    private final IBProcessDefinitionService processDefinitionService;
    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final RepositoryService repositoryService;
    private final HistoryService historyService;
    private final ManagementService managementService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public String startProcess(Long businessKey, Long busId, Map<String, Object> variables) {
        log.info("启动流程实例，业务键：{}，业务ID：{}", businessKey, busId);
        
        try {
            // 1. 根据busId查询流程配置（需要从ProcessApprovalSubmitDTO中获取busType）
            // 这里需要修改方法签名来接收busType参数
            throw new UnsupportedOperationException("此方法已废弃，请使用startProcess(Long businessKey, Long busId, Integer busType, Map<String, Object> variables)");
            
        } catch (Exception e) {
            log.error("启动流程实例失败，业务键：{}，业务ID：{}", businessKey, busId, e);
            throw new RuntimeException("启动流程实例失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String startProcess(Long businessKey, Long busId, Integer busType, Map<String, Object> variables) {
        log.info("启动流程实例，业务键：{}，业务ID：{}，业务类型：{}", businessKey, busId, busType);
        
        try {
            // 1. 根据busId和busType获取流程配置
            ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(busId, busType);
            if (processConfig == null) {
                throw new RuntimeException("未找到业务ID为" + busId + "，业务类型为" + busType + "的流程配置");
            }
            
            if (!processConfig.getHasPublishedVersion()) {
                throw new RuntimeException("流程定义尚未发布，无法启动流程实例");
            }
            
            // 2. 获取已发布版本的 deployment_id
            String deploymentId = processConfig.getLatestPublishedVersion().getDeploymentId();
            if (deploymentId == null || deploymentId.trim().isEmpty()) {
                throw new RuntimeException("流程版本未部署到Flowable，无法启动流程实例");
            }
            
            // 3. 通过 deployment_id 查询流程定义
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deploymentId)
                    .singleResult();
            
            if (processDefinition == null) {
                throw new RuntimeException("未找到部署ID为" + deploymentId + "的流程定义");
            }
            
            // 4. 使用流程定义ID启动流程实例
            ProcessInstance processInstance = runtimeService.startProcessInstanceById(
                    processDefinition.getId(),
                    businessKey.toString(),
                    variables
            );
            
            log.info("流程实例启动成功，流程实例ID：{}，流程定义ID：{}，部署ID：{}", 
                    processInstance.getId(), processDefinition.getId(), deploymentId);
            
            return processInstance.getId();
            
        } catch (Exception e) {
            log.error("启动流程实例失败，业务键：{}，业务ID：{}，业务类型：{}", businessKey, busId, busType, e);
            throw new RuntimeException("启动流程实例失败: " + e.getMessage(), e);
        }
    }


    @Override
    public boolean processTask(String processInstanceId, String taskId, String operationType, 
                              String comment, Map<String, Object> variables) {
        log.info("处理任务，流程实例ID：{}，任务ID：{}，操作类型：{}", 
                processInstanceId, taskId, operationType);
        
        try {
            // 1. 查找任务
            Task task = taskService.createTaskQuery()
                    .taskId(taskId)
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            if (task == null) {
                log.warn("未找到指定的任务，任务ID：{}，流程实例ID：{}", taskId, processInstanceId);
                return false;
            }
            
            // 2. 添加审批意见
            if (StringUtils.hasText(comment)) {
                taskService.addComment(taskId, processInstanceId, comment);
                log.info("添加审批意见成功，任务ID：{}，意见：{}", taskId, comment);
            }
            
            // 3. 设置流程变量
            if (variables != null && !variables.isEmpty()) {
                taskService.setVariables(taskId, variables);
                log.info("设置流程变量成功，任务ID：{}，变量数量：{}", taskId, variables.size());
            }
            
            // 4. 根据操作类型执行相应操作
            switch (operationType.toUpperCase()) {
                case "APPROVE":
                    // 同意：设置通过标记并完成任务，流程继续
                    
                    Map<String, Object> approveVariables = new HashMap<>();
                    approveVariables.put("approved", true);
                    approveVariables.put("rejected", false);
                    taskService.complete(taskId, approveVariables);
                    log.info("任务完成（同意），任务ID：{}", taskId);
                    break;
                    
                case "REJECT":
                    // 拒绝：设置拒绝标记并完成任务
                    Map<String, Object> rejectVariables = new HashMap<>();
                    rejectVariables.put("approved", false);
                    rejectVariables.put("rejected", true);
                    taskService.complete(taskId, rejectVariables);
                    log.info("任务完成（拒绝），任务ID：{}", taskId);
                    break;
                    
                case "ROLLBACK":
                    // 回退：需要指定回退目标节点
                    String targetActivityId = variables != null ? (String) variables.get("targetActivityId") : null;
                    if (StringUtils.hasText(targetActivityId)) {
                        try {
                            // 获取当前任务信息
                            Task currentTask = taskService.createTaskQuery().taskId(taskId).singleResult();
                            if (currentTask != null) {
                                // 使用Flowable的运行时服务进行回退操作
                                runtimeService.createChangeActivityStateBuilder()
                                    .processInstanceId(currentTask.getProcessInstanceId())
                                    .moveActivityIdTo(currentTask.getTaskDefinitionKey(), targetActivityId)
                                    .changeState();
                                    
                                log.info("任务回退成功，任务ID：{}，回退到节点：{}", taskId, targetActivityId);
                            } else {
                                log.warn("未找到任务，回退失败，任务ID：{}", taskId);
                                return false;
                            }
                        } catch (Exception e) {
                            log.error("回退操作失败，任务ID：{}，目标节点：{}", taskId, targetActivityId, e);
                            return false;
                        }
                    } else {
                        log.warn("回退操作缺少目标节点参数（targetActivityId），任务ID：{}", taskId);
                        return false;
                    }
                    break;
                    
                case "DELEGATE":
                    // 委派：需要委派人参数
                    String delegateUser = variables != null ? (String) variables.get("delegateUser") : null;
                    if (StringUtils.hasText(delegateUser)) {
                        taskService.delegateTask(taskId, delegateUser);
                        log.info("任务委派成功，任务ID：{}，委派给：{}", taskId, delegateUser);
                    } else {
                        log.warn("委派操作缺少委派人参数，任务ID：{}", taskId);
                        return false;
                    }
                    break;
                    
                default:
                    log.warn("不支持的操作类型：{}，任务ID：{}", operationType, taskId);
                    return false;
            }
            
            return true;
            
        } catch (Exception e) {
            log.error("处理任务失败，任务ID：{}，操作类型：{}", taskId, operationType, e);
            return false;
        }
    }

    @Override
    public void cancelProcess(String processInstanceId, String reason) {
        log.info("取消流程实例：{}，理由：{}", processInstanceId, reason);
        
        try {
            // 1. 查找流程实例
            ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            if (processInstance == null) {
                log.warn("流程实例不存在或已结束：{}", processInstanceId);
                return;
            }
            
            // 2. 删除流程实例
            runtimeService.deleteProcessInstance(processInstanceId, reason);
            
            log.info("流程实例取消成功：{}，原因：{}", processInstanceId, reason);
            
        } catch (Exception e) {
            log.error("取消流程实例失败：{}", processInstanceId, e);
            throw new RuntimeException("取消流程实例失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void suspendProcess(String processInstanceId, String reason) {
        log.info("暂停流程实例：{}，理由：{}", processInstanceId, reason);
        
        try {
            // 1. 查找流程实例
            ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            if (processInstance == null) {
                log.warn("流程实例不存在或已结束：{}", processInstanceId);
                return;
            }
            
            // 2. 暂停流程实例
            runtimeService.suspendProcessInstanceById(processInstanceId);
            
            log.info("流程实例暂停成功：{}，原因：{}", processInstanceId, reason);
            
        } catch (Exception e) {
            log.error("暂停流程实例失败：{}", processInstanceId, e);
            throw new RuntimeException("暂停流程实例失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void resumeProcess(String processInstanceId, String reason) {
        log.info("恢复流程实例：{}，理由：{}", processInstanceId, reason);
        
        try {
            // 1. 查找流程实例
            ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            if (processInstance == null) {
                log.warn("流程实例不存在或已结束：{}", processInstanceId);
                return;
            }
            
            // 2. 激活流程实例
            runtimeService.activateProcessInstanceById(processInstanceId);
            
            log.info("流程实例恢复成功：{}，原因：{}", processInstanceId, reason);
            
        } catch (Exception e) {
            log.error("恢复流程实例失败：{}", processInstanceId, e);
            throw new RuntimeException("恢复流程实例失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ProcessApprovalVO.ApprovalHistoryVO> getProcessHistory(String processInstanceId) {
        log.info("获取流程历史记录，流程实例ID：{}", processInstanceId);
        
        try {
            List<ProcessApprovalVO.ApprovalHistoryVO> historyList = new ArrayList<>();
            
            // 1. 查询历史任务
            List<HistoricTaskInstance> historicTasks = historyService.createHistoricTaskInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .orderByTaskCreateTime()
                    .asc()
                    .list();
            
            for (HistoricTaskInstance historicTask : historicTasks) {
                ProcessApprovalVO.ApprovalHistoryVO historyVO = new ProcessApprovalVO.ApprovalHistoryVO();
                historyVO.setTaskId(historicTask.getId());
                historyVO.setBpmnNodeId(historicTask.getTaskDefinitionKey());
                historyVO.setNodeName(historicTask.getName() != null ? historicTask.getName() : "未命名节点");
                
                // 设置处理人信息
                if (StringUtils.hasText(historicTask.getAssignee())) {
                    ProcessApprovalVO.UserSimpleInfo handler = new ProcessApprovalVO.UserSimpleInfo();
                    handler.setUserId(Long.valueOf(historicTask.getAssignee()));
                    handler.setRealName(getUserRealName(historicTask.getAssignee()));
                    historyVO.setHandler(handler);
                }
                
                // 设置处理时间和耗时
                historyVO.setHandleTime(historicTask.getEndTime() != null ? 
                        LocalDateTime.ofInstant(historicTask.getEndTime().toInstant(), ZoneId.systemDefault()) : null);
                
                if (historicTask.getCreateTime() != null && historicTask.getEndTime() != null) {
                    long duration = (historicTask.getEndTime().getTime() - historicTask.getCreateTime().getTime()) / (1000 * 60);
                    historyVO.setDuration(duration);
                }
                
                // 获取审批意见
                List<org.flowable.engine.task.Comment> comments = taskService.getTaskComments(historicTask.getId());
                if (!comments.isEmpty()) {
                    historyVO.setComment(comments.get(comments.size() - 1).getFullMessage());
                }
                
                // 从历史任务变量中获取真实的审批结果
                BusNodeApprovalStatusEnum nodeStatus = getNodeApprovalStatusFromHistory(historicTask);
                historyVO.setBusNodeApprovalStatus(nodeStatus);
                
                // 根据审批状态设置其他字段
                if (historicTask.getEndTime() != null) {
                    // 任务已完成，根据审批状态设置
                    switch (nodeStatus) {
                        case APPROVED:
                        case AUTO_APPROVED:
                            historyVO.setApproved(true);
                            historyVO.setOperationType("APPROVE");
                            historyVO.setOperationTypeDesc("已通过");
                            break;
                        case REJECTED:
                        case AUTO_REJECTED:
                            historyVO.setApproved(false);
                            historyVO.setOperationType("REJECT");
                            historyVO.setOperationTypeDesc("已拒绝");
                            break;
                        case ROLLBACK:
                        case AUTO_ROLLBACK:
                            historyVO.setApproved(false);
                            historyVO.setOperationType("ROLLBACK");
                            historyVO.setOperationTypeDesc("已回退");
                            break;
                        case CANCELLED:
                            historyVO.setApproved(false);
                            historyVO.setOperationType("CANCEL");
                            historyVO.setOperationTypeDesc("已取消");
                            break;
                        default:
                            historyVO.setApproved(true);
                            historyVO.setOperationType("COMPLETE");
                            historyVO.setOperationTypeDesc("已完成");
                            break;
                    }
                } else {
                    // 任务未完成
                    historyVO.setApproved(null);
                    historyVO.setOperationType("PENDING");
                    historyVO.setOperationTypeDesc("待处理");
                }
                
                historyList.add(historyVO);
            }
            
            return historyList;
            
        } catch (Exception e) {
            log.error("获取流程历史记录失败，流程实例ID：{}", processInstanceId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public String getCurrentNodeName(String processInstanceId) {
        log.info("获取当前节点名称，流程实例ID：{}", processInstanceId);
        
        try {
            // 1. 查询活动任务
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            
            if (!activeTasks.isEmpty()) {
                Task currentTask = activeTasks.get(0);
                String nodeName = currentTask.getName() != null ? currentTask.getName() : "未命名节点";
                log.info("找到当前活动节点：{}，流程实例ID：{}", nodeName, processInstanceId);
                return nodeName;
            }
            
            // 2. 如果没有活动任务，检查流程是否已结束
            HistoricProcessInstance historicProcess = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            if (historicProcess != null && historicProcess.getEndTime() != null) {
                return "流程已结束";
            }
            
            return "无活动节点";
            
        } catch (Exception e) {
            log.error("获取当前节点名称失败，流程实例ID：{}", processInstanceId, e);
            return "查询失败";
        }
    }

    @Override
    public String getCurrentTaskId(String processInstanceId) {
        log.info("获取当前任务ID，流程实例ID：{}", processInstanceId);
        
        try {
            // 查询活动任务
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            
            if (!activeTasks.isEmpty()) {
                Task currentTask = activeTasks.get(0);
                String taskId = currentTask.getId();
                log.info("找到当前活动任务ID：{}，流程实例ID：{}", taskId, processInstanceId);
                return taskId;
            }
            
            log.info("未找到活动任务，流程实例ID：{}", processInstanceId);
            return null;
            
        } catch (Exception e) {
            log.error("获取当前任务ID失败，流程实例ID：{}", processInstanceId, e);
            return null;
        }
    }

    @Override
    public List<ProcessApprovalVO.UserSimpleInfo> getCurrentApprovers(String processInstanceId) {
        log.info("获取当前审批人列表，流程实例ID：{}", processInstanceId);
        
        try {
            List<ProcessApprovalVO.UserSimpleInfo> approvers = new ArrayList<>();
            
            // 1. 查询活动任务
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            
            for (Task task : activeTasks) {
                if (StringUtils.hasText(task.getAssignee())) {
                    ProcessApprovalVO.UserSimpleInfo approver = new ProcessApprovalVO.UserSimpleInfo();
                    approver.setUserId(Long.valueOf(task.getAssignee()));
                    approver.setRealName(getUserRealName(task.getAssignee()));
                    approvers.add(approver);
                }
            }
            
            log.info("找到{}个当前审批人，流程实例ID：{}", approvers.size(), processInstanceId);
            return approvers;
            
        } catch (Exception e) {
            log.error("获取当前审批人列表失败，流程实例ID：{}", processInstanceId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public Long getPendingTaskCount(Long userId) {
        log.info("获取用户待办任务数量，用户ID：{}", userId);
        
        try {
            // 查询分配给用户的活动任务数量
            long count = taskService.createTaskQuery()
                    .taskAssignee(userId.toString())
                    .active()
                    .count();
            
            log.info("用户{}的待办任务数量：{}", userId, count);
            return count;
            
        } catch (Exception e) {
            log.error("获取用户待办任务数量失败，用户ID：{}", userId, e);
            return 0L;
        }
    }

    @Override
    public List<Map<String, Object>> getPendingTasks(Long userId, Integer pageNum, Integer pageSize) {
        log.info("获取用户待办任务列表，用户ID：{}，页码：{}，页大小：{}", userId, pageNum, pageSize);
        
        try {
            List<Map<String, Object>> taskList = new ArrayList<>();
            
            // 分页查询分配给用户的活动任务
            List<Task> tasks = taskService.createTaskQuery()
                    .taskAssignee(userId.toString())
                    .active()
                    .orderByTaskCreateTime()
                    .desc()
                    .listPage((pageNum - 1) * pageSize, pageSize);
            
            for (Task task : tasks) {
                Map<String, Object> taskInfo = new HashMap<>();
                taskInfo.put("taskId", task.getId());
                taskInfo.put("taskName", task.getName());
                taskInfo.put("processInstanceId", task.getProcessInstanceId());
                taskInfo.put("createTime", task.getCreateTime() != null ? 
                        LocalDateTime.ofInstant(task.getCreateTime().toInstant(), ZoneId.systemDefault()) : null);
                taskInfo.put("dueDate", task.getDueDate() != null ? 
                        LocalDateTime.ofInstant(task.getDueDate().toInstant(), ZoneId.systemDefault()) : null);
                taskInfo.put("priority", task.getPriority());
                taskInfo.put("description", task.getDescription());
                
                // 获取流程实例信息
                ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                        .processInstanceId(task.getProcessInstanceId())
                        .singleResult();
                
                if (processInstance != null) {
                    taskInfo.put("businessKey", processInstance.getBusinessKey());
                    taskInfo.put("processDefinitionName", processInstance.getProcessDefinitionName());
                }
                
                taskList.add(taskInfo);
            }
            
            log.info("获取到{}个待办任务，用户ID：{}", taskList.size(), userId);
            return taskList;
            
        } catch (Exception e) {
            log.error("获取用户待办任务列表失败，用户ID：{}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public Map<String, Object> getProcessDefinition(String processDefinitionId) {
        log.info("获取流程定义信息，流程定义ID：{}", processDefinitionId);
        
        try {
            Map<String, Object> definitionInfo = new HashMap<>();
            
            // 查询流程定义
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(processDefinitionId)
                    .singleResult();
            
            if (processDefinition != null) {
                definitionInfo.put("id", processDefinition.getId());
                definitionInfo.put("key", processDefinition.getKey());
                definitionInfo.put("name", processDefinition.getName());
                definitionInfo.put("version", processDefinition.getVersion());
                definitionInfo.put("deploymentId", processDefinition.getDeploymentId());
                definitionInfo.put("resourceName", processDefinition.getResourceName());
                definitionInfo.put("hasStartFormKey", processDefinition.hasStartFormKey());
                definitionInfo.put("suspended", processDefinition.isSuspended());
                
                // 获取流程模型
                BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
                if (bpmnModel != null) {
                    Process process = bpmnModel.getMainProcess();
                    if (process != null) {
                        definitionInfo.put("processId", process.getId());
                        definitionInfo.put("documentation", process.getDocumentation());
                        definitionInfo.put("elementCount", process.getFlowElements().size());
                    }
                }
            }
            
            return definitionInfo;
            
        } catch (Exception e) {
            log.error("获取流程定义信息失败，流程定义ID：{}", processDefinitionId, e);
            return new HashMap<>();
        }
    }

    @Override
    public String generateProcessImage(String processInstanceId) {
        log.info("生成流程图片，流程实例ID：{}", processInstanceId);
        
        try {
            // 1. 获取流程实例信息
            ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            
            String processDefinitionId = null;
            
            if (processInstance != null) {
                processDefinitionId = processInstance.getProcessDefinitionId();
            } else {
                // 查询历史流程实例
                HistoricProcessInstance historicProcess = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId)
                        .singleResult();
                
                if (historicProcess == null) {
                    log.warn("流程实例不存在：{}", processInstanceId);
                    return null;
                }
                processDefinitionId = historicProcess.getProcessDefinitionId();
            }
            
            // 2. 获取流程定义和BPMN模型
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            if (bpmnModel == null) {
                log.warn("无法获取流程定义模型，流程定义ID：{}", processDefinitionId);
                return null;
            }
            
            // 3. 获取当前活动的节点
            List<String> activeActivityIds = new ArrayList<>();
            if (processInstance != null) {
                List<Execution> executions = runtimeService.createExecutionQuery()
                        .processInstanceId(processInstanceId)
                        .list();
                
                for (Execution execution : executions) {
                    if (StringUtils.hasText(execution.getActivityId())) {
                        activeActivityIds.add(execution.getActivityId());
                    }
                }
            }
            
            // 4. 生成流程图片
            String imageUrl = generateProcessDiagramImage(processDefinitionId, bpmnModel, activeActivityIds, processInstanceId);
            
            log.info("流程图片生成完成，URL：{}", imageUrl);
            return imageUrl;
            
        } catch (Exception e) {
            log.error("生成流程图片失败，流程实例ID：{}", processInstanceId, e);
            return null;
        }
    }

    @Override
    public boolean validateProcessDefinition(String processDefinitionJson) {
        log.info("验证流程定义JSON格式，JSON长度：{}", 
                processDefinitionJson != null ? processDefinitionJson.length() : 0);
        
        try {
            if (!StringUtils.hasText(processDefinitionJson)) {
                return false;
            }
            
            // 1. 检查JSON格式
            Map<String, Object> jsonMap = JSONUtil.toBean(processDefinitionJson, Map.class);
            
            // 2. 验证必要字段
            if (!jsonMap.containsKey("processKey") || !jsonMap.containsKey("processName")) {
                log.warn("流程定义缺少必要字段：processKey或processName");
                return false;
            }
            
            // 3. 验证节点配置
            if (!jsonMap.containsKey("nodes") || !(jsonMap.get("nodes") instanceof List)) {
                log.warn("流程定义缺少节点配置");
                return false;
            }
            
            // 4. 验证流转条件（简化验证）
            List<?> nodes = (List<?>) jsonMap.get("nodes");
            if (nodes.isEmpty()) {
                log.warn("流程定义节点列表为空");
                return false;
            }
            
            log.info("流程定义验证通过");
            return true;
            
        } catch (Exception e) {
            log.error("验证流程定义失败", e);
            return false;
        }
    }

    @Override
    public String deployProcessDefinition(String deploymentName, String processDefinitionKey, String bpmnXml) {
        log.info("部署流程定义，部署名称：{}，流程定义键：{}，BPMN XML长度：{}", 
                deploymentName, processDefinitionKey, bpmnXml != null ? bpmnXml.length() : 0);
        
        try {
            // 1. 验证参数
            if (!StringUtils.hasText(deploymentName)) {
                throw new IllegalArgumentException("部署名称不能为空");
            }
            if (!StringUtils.hasText(processDefinitionKey)) {
                throw new IllegalArgumentException("流程定义键不能为空");
            }
            if (!StringUtils.hasText(bpmnXml)) {
                throw new IllegalArgumentException("BPMN XML不能为空");
            }
            
            // 2. 使用Flowable RepositoryService进行部署
            Deployment deployment = repositoryService.createDeployment()
                    .name(deploymentName)
                    .key(processDefinitionKey)
                    .addString(processDefinitionKey + ".bpmn20.xml", bpmnXml)
                    .deploy();
            
            String deploymentId = deployment.getId();
            log.info("流程定义部署成功，部署ID：{}，流程定义键：{}", deploymentId, processDefinitionKey);
            
            return deploymentId;
            
        } catch (Exception e) {
            log.error("部署流程定义失败", e);
            throw new RuntimeException("部署流程定义失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 根据用户ID获取真实用户名称
     * 这里实现了一个基础的用户信息查询逻辑
     */
    private String getUserRealName(String userId) {
        if (!StringUtils.hasText(userId)) {
            return "未知用户";
        }
        
        try {
            Long userIdLong = Long.valueOf(userId);
            // 用户信息查询
            Map<Long, String> userMap = getUserInfoMap();
            return userMap.getOrDefault(userIdLong, "用户" + userId);
            
        } catch (NumberFormatException e) {
            log.warn("无效的用户ID格式：{}", userId);
            return "用户" + userId;
        } catch (Exception e) {
            log.error("查询用户信息失败，用户ID：{}", userId, e);
            return "用户" + userId;
        }
    }
    
    /**
     * 获取用户信息映射表（模拟数据）
     * 实际项目中应该从数据库或用户服务中获取
     */
    private Map<Long, String> getUserInfoMap() {
        Map<Long, String> userMap = new HashMap<>();
        CommonResponse<Map<Long, UserBasicInfoVo>> basicInfoAll = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> basicInfoMap = basicInfoAll.getInfo();
        // 转换成id -> nickname
        userMap = basicInfoMap.values().stream().collect(Collectors.toMap(UserBasicInfoVo::getId, UserBasicInfoVo::getNickname));
        return userMap;
    }
    
    /**
     * 生成流程图片
     */
    private String generateProcessDiagramImage(String processDefinitionId, BpmnModel bpmnModel, 
                                              List<String> activeActivityIds, String processInstanceId) {
        try {
            // 这里实现实际的流程图生成逻辑
            // 1. 可以使用Flowable的内置图形生成器
            // 2. 或者自定义图形生成逻辑
            // 3. 将生成的图片保存到文件系统或对象存储
            // 4. 返回可访问的URL
            
            // 暂时返回一个模拟的URL，实际项目中需要：
            // - 使用ProcessDiagramGenerator生成图片
            // - 上传到文件存储服务（如MinIO、OSS等）
            // - 返回可访问的URL
            
            String timestamp = String.valueOf(System.currentTimeMillis());
            String imageUrl = "/api/process/image/" + processInstanceId + "_" + timestamp + ".png";
            
            log.info("流程图片已准备生成，图片URL：{}，活跃节点数：{}", imageUrl, activeActivityIds.size());
            
            // 可以在这里添加实际的图片生成和上传逻辑
            // generateAndUploadDiagram(bpmnModel, activeActivityIds, imageUrl);
            
            return imageUrl;
            
        } catch (Exception e) {
            log.error("生成流程图片失败，流程定义ID：{}，流程实例ID：{}", processDefinitionId, processInstanceId, e);
            return null;
        }
    }

    @Override
    public boolean deleteProcessDeployment(String deploymentId, boolean cascade) {
        log.info("删除流程部署，部署ID：{}，级联删除：{}", deploymentId, cascade);
        
        try {
            if (!StringUtils.hasText(deploymentId)) {
                log.warn("部署ID为空，无法删除");
                return false;
            }
            
            // 1. 检查部署是否存在
            Deployment deployment = repositoryService.createDeploymentQuery()
                    .deploymentId(deploymentId)
                    .singleResult();
            
            if (deployment == null) {
                log.warn("部署不存在，部署ID：{}", deploymentId);
                return false;
            }
            
            // 2. 如果级联删除，先检查是否有活跃的流程实例
            if (cascade) {
                List<ProcessInstance> activeInstances = runtimeService.createProcessInstanceQuery()
                        .deploymentId(deploymentId)
                        .list();
                
                if (!activeInstances.isEmpty()) {
                    log.info("发现{}个活跃的流程实例，将一并删除", activeInstances.size());
                    
                    // 删除所有活跃的流程实例
                    for (ProcessInstance instance : activeInstances) {
                        try {
                            runtimeService.deleteProcessInstance(instance.getId(), "部署删除时级联删除");
                            log.info("删除流程实例：{}", instance.getId());
                        } catch (Exception e) {
                            log.error("删除流程实例失败：{}", instance.getId(), e);
                        }
                    }
                }
            } else {
                // 3. 非级联删除时，检查是否有活跃实例
                List<ProcessInstance> activeInstances = runtimeService.createProcessInstanceQuery()
                        .deploymentId(deploymentId)
                        .list();
                
                if (!activeInstances.isEmpty()) {
                    log.warn("部署下存在{}个活跃的流程实例，无法删除部署。部署ID：{}", 
                            activeInstances.size(), deploymentId);
                    throw new RuntimeException("部署下存在活跃的流程实例，无法删除。请先完成或取消相关流程实例，或使用级联删除");
                }
            }
            
            // 4. 删除部署
            repositoryService.deleteDeployment(deploymentId, cascade);
            
            log.info("流程部署删除成功，部署ID：{}，级联删除：{}", deploymentId, cascade);
            return true;
            
        } catch (Exception e) {
            log.error("删除流程部署失败，部署ID：{}，级联删除：{}", deploymentId, cascade, e);
            throw new RuntimeException("删除流程部署失败: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean hasActiveProcessInstances(Long busId) {
        log.debug("检查活跃流程实例，业务ID：{}", busId);
        
        try {
            if (busId == null) {
                return false;
            }
            
            // 1. 根据业务ID查询流程配置
            BProcessConfig processConfig = processConfigService.getByBusId(busId);
            if (processConfig == null) {
                log.debug("未找到业务ID为{}的流程配置", busId);
                return false;
            }
            
            // 2. 如果流程配置已发布，检查是否有活跃实例
            if (Boolean.TRUE.equals(processConfig.getPublished()) && 
                StringUtils.hasText(processConfig.getDeploymentId())) {
                
                String processDefinitionKey = "process_" + busId;
                List<ProcessInstance> activeInstances = runtimeService.createProcessInstanceQuery()
                        .processDefinitionKey(processDefinitionKey)
                        .active()
                        .list();
                
                boolean hasActive = !activeInstances.isEmpty();
                log.debug("业务ID：{}，活跃流程实例数量：{}", busId, activeInstances.size());
                return hasActive;
            }
            
            return false;
            
        } catch (Exception e) {
            log.error("检查活跃流程实例失败，业务ID：{}", busId, e);
            // 发生异常时保守处理，假定有活跃实例
            return true;
        }
    }

    @Override
    public String getCurrentBpmnNodeId(String processInstanceId) {
        log.info("获取当前节点BPMN ID，流程实例ID：{}", processInstanceId);
        
        try {
            // 查询活动任务
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            
            if (!activeTasks.isEmpty()) {
                Task currentTask = activeTasks.get(0);
                String bpmnNodeId = currentTask.getTaskDefinitionKey();
                log.info("找到当前活动节点BPMN ID：{}，流程实例ID：{}", bpmnNodeId, processInstanceId);
                return bpmnNodeId;
            }
            
            log.info("未找到活动任务，流程实例ID：{}", processInstanceId);
            return null;
            
        } catch (Exception e) {
            log.error("获取当前节点BPMN ID失败，流程实例ID：{}", processInstanceId, e);
            return null;
        }
    }

    @Override
    public Map<String, Object> getCurrentNodeInfo(String processInstanceId) {
        log.info("开始获取当前节点完整信息，流程实例ID：{}", processInstanceId);
        
        Map<String, Object> nodeInfo = new HashMap<>();
        
        try {
            // 查询当前活动任务
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            
            if (activeTasks.isEmpty()) {
                log.warn("未找到活动任务，流程实例ID：{}", processInstanceId);
                nodeInfo.put("taskId", null);
                nodeInfo.put("nodeName", null);
                nodeInfo.put("bpmnNodeId", null);
                nodeInfo.put("approvers", new ArrayList<>());
                return nodeInfo;
            }
            
            // 获取第一个活动任务
            Task currentTask = activeTasks.get(0);
            String taskId = currentTask.getId();
            String bpmnNodeId = currentTask.getTaskDefinitionKey();
            String nodeName = currentTask.getName();
            
            // 获取当前审批人
            List<ProcessApprovalVO.UserSimpleInfo> approvers = getCurrentApprovers(processInstanceId);
            
            // 组装返回信息
            nodeInfo.put("taskId", taskId);
            nodeInfo.put("nodeName", nodeName);
            nodeInfo.put("bpmnNodeId", bpmnNodeId);
            nodeInfo.put("approvers", approvers);
            
            log.info("获取当前节点完整信息成功，任务ID：{}，节点名称：{}，BPMN节点ID：{}", 
                    taskId, nodeName, bpmnNodeId);
            
        } catch (Exception e) {
            log.error("获取当前节点完整信息失败，流程实例ID：{}", processInstanceId, e);
            nodeInfo.put("taskId", null);
            nodeInfo.put("nodeName", null);
            nodeInfo.put("bpmnNodeId", null);
            nodeInfo.put("approvers", new ArrayList<>());
        }
        
        return nodeInfo;
    }

    /**
     * 从历史任务中获取节点审批状态
     * 
     * @param historicTask 历史任务实例
     * @return 节点审批状态
     */
    private BusNodeApprovalStatusEnum getNodeApprovalStatusFromHistory(HistoricTaskInstance historicTask) {
        try {
            // 1. 尝试从任务局部变量中获取
            List<HistoricVariableInstance> taskVariables = historyService.createHistoricVariableInstanceQuery()
                    .taskId(historicTask.getId())
                    .variableName("busNodeApprovalStatus")
                    .list();
            
            if (!taskVariables.isEmpty()) {
                String statusStr = (String) taskVariables.get(0).getValue();
                if (statusStr != null && !statusStr.trim().isEmpty()) {
                    try {
                        return BusNodeApprovalStatusEnum.fromStatus(statusStr);
                    } catch (IllegalArgumentException e) {
                        log.warn("无效的审批状态：{}，任务ID：{}", statusStr, historicTask.getId());
                    }
                }
            }
            
            // 2. 尝试从流程变量中获取（任务完成时的状态）
            if (historicTask.getEndTime() != null) {
                List<HistoricVariableInstance> processVariables = historyService.createHistoricVariableInstanceQuery()
                        .processInstanceId(historicTask.getProcessInstanceId())
                        .variableName("busNodeApprovalStatus")
                        .list();
                
                // 查找与当前任务相关的变量（通过任务ID匹配）
                for (HistoricVariableInstance variable : processVariables) {
                    if (historicTask.getId().equals(variable.getTaskId())) {
                        String statusStr = (String) variable.getValue();
                        if (statusStr != null && !statusStr.trim().isEmpty()) {
                            try {
                                return BusNodeApprovalStatusEnum.fromStatus(statusStr);
                            } catch (IllegalArgumentException e) {
                                log.warn("无效的审批状态：{}，任务ID：{}", statusStr, historicTask.getId());
                            }
                        }
                    }
                }
            }
            
            // 3. 根据任务完成情况推断
            if (historicTask.getEndTime() != null) {
                // 任务已完成，默认为通过
                return BusNodeApprovalStatusEnum.APPROVED;
            } else {
                // 任务未完成
                return BusNodeApprovalStatusEnum.PENDING;
            }
            
        } catch (Exception e) {
            log.warn("获取历史任务审批状态失败，任务ID：{}", historicTask.getId(), e);
            return historicTask.getEndTime() != null ? BusNodeApprovalStatusEnum.APPROVED : BusNodeApprovalStatusEnum.PENDING;
        }
    }
} 