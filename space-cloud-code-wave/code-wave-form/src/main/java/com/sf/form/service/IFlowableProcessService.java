package com.sf.form.service;

import com.sf.form.model.vo.ProcessApprovalVO;

import java.util.List;
import java.util.Map;

/**
 * Flowable流程服务接口
 * 用于与Flowable流程引擎进行交互
 *
 * @author system
 * @since 2025-01-01
 */
public interface IFlowableProcessService {

    /**
     * 启动流程实例（旧版本，已废弃）
     *
     * @param businessKey 业务主键
     * @param busId 业务ID，用于查询流程配置
     * @param variables 流程变量
     * @return 流程实例ID
     * @deprecated 请使用 startProcess(Long businessKey, Long busId, Integer busType, Map<String, Object> variables)
     */
    @Deprecated
    String startProcess(Long businessKey, Long busId, Map<String, Object> variables);

    /**
     * 启动流程实例（新版本，支持busId+busType）
     *
     * @param businessKey 业务主键
     * @param busId 业务ID
     * @param busType 业务类型
     * @param variables 流程变量
     * @return 流程实例ID
     */
    String startProcess(Long businessKey, Long busId, Integer busType, Map<String, Object> variables);

    /**
     * 处理任务
     *
     * @param processInstanceId 流程实例ID
     * @param taskId 任务ID
     * @param operationType 操作类型
     * @param comment 处理意见
     * @param variables 流程变量
     * @return 处理结果
     */
    boolean processTask(String processInstanceId, String taskId, String operationType, 
                       String comment, Map<String, Object> variables);

    /**
     * 取消流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason 取消理由
     */
    void cancelProcess(String processInstanceId, String reason);

    /**
     * 暂停流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason 暂停理由
     */
    void suspendProcess(String processInstanceId, String reason);

    /**
     * 恢复流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason 恢复理由
     */
    void resumeProcess(String processInstanceId, String reason);

    /**
     * 获取流程历史记录
     *
     * @param processInstanceId 流程实例ID
     * @return 审批历史记录列表
     */
    List<ProcessApprovalVO.ApprovalHistoryVO> getProcessHistory(String processInstanceId);

    /**
     * 获取当前节点名称
     *
     * @param processInstanceId 流程实例ID
     * @return 当前节点名称
     */
    String getCurrentNodeName(String processInstanceId);

    /**
     * 获取当前任务ID
     *
     * @param processInstanceId 流程实例ID
     * @return 当前任务ID，如果没有活动任务则返回null
     */
    String getCurrentTaskId(String processInstanceId);

    /**
     * 获取当前审批人列表
     *
     * @param processInstanceId 流程实例ID
     * @return 当前审批人列表
     */
    List<ProcessApprovalVO.UserSimpleInfo> getCurrentApprovers(String processInstanceId);

    /**
     * 获取用户待办任务数量
     *
     * @param userId 用户ID
     * @return 待办任务数量
     */
    Long getPendingTaskCount(Long userId);

    /**
     * 获取用户待办任务列表
     *
     * @param userId 用户ID
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 待办任务列表
     */
    List<Map<String, Object>> getPendingTasks(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取流程定义信息
     *
     * @param processDefinitionId 流程定义ID
     * @return 流程定义信息
     */
    Map<String, Object> getProcessDefinition(String processDefinitionId);

    /**
     * 生成流程图片
     *
     * @param processInstanceId 流程实例ID
     * @return 流程图片URL
     */
    String generateProcessImage(String processInstanceId);

    /**
     * 验证流程定义JSON格式
     *
     * @param processDefinitionJson 流程定义JSON
     * @return 验证结果
     */
    boolean validateProcessDefinition(String processDefinitionJson);

    /**
     * 部署流程定义
     *
     * @param deploymentName 部署名称
     * @param processDefinitionKey 流程定义键
     * @param bpmnXml BPMN XML内容
     * @return 部署ID
     */
    String deployProcessDefinition(String deploymentName, String processDefinitionKey, String bpmnXml);

    /**
     * 删除流程部署
     *
     * @param deploymentId 部署ID
     * @param cascade 是否级联删除（删除相关的流程实例）
     * @return 删除结果
     */
    boolean deleteProcessDeployment(String deploymentId, boolean cascade);

    /**
     * 检查是否有活跃的流程实例
     *
     * @param busId 业务ID
     * @return 是否有活跃实例
     */
    boolean hasActiveProcessInstances(Long busId);

    /**
     * 获取当前节点BPMN ID
     *
     * @param processInstanceId 流程实例ID
     * @return 当前节点BPMN ID
     */
    String getCurrentBpmnNodeId(String processInstanceId);

    /**
     * 获取当前节点完整信息
     *
     * @param processInstanceId 流程实例ID
     * @return 当前节点信息Map，包含taskId、nodeName、bpmnNodeId、approvers
     */
    Map<String, Object> getCurrentNodeInfo(String processInstanceId);
} 