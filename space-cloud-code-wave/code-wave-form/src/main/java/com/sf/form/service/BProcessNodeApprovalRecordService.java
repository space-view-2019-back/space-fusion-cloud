package com.sf.form.service;

import com.sf.form.model.entity.BProcessNodeApprovalRecord;
import com.sf.form.model.enums.NodeApprovalRecordStatusEnum;
import java.util.List;

/**
 * 流程节点审批记录服务接口
 *
 * @author system
 * @since 2025-01-16
 */
public interface BProcessNodeApprovalRecordService {
    
    /**
     * 记录节点审批结果
     */
    void recordNodeApproval(String processInstanceId, String bpmnNodeId,
                            String dingTalkNodeId, String nodeName, String nodeType,
                            NodeApprovalRecordStatusEnum approvalStatus, String approverId,
                            String approverName, String comment);
    
    /**
     * 批量记录节点审批结果
     */
    void batchRecordNodeApproval(List<BProcessNodeApprovalRecord> records);
    
    /**
     * 根据流程实例ID获取所有节点审批记录
     */
    List<BProcessNodeApprovalRecord> getNodeApprovalRecords(String processInstanceId);
    
    /**
     * 根据流程实例ID和BPMN节点ID获取审批记录
     */
    BProcessNodeApprovalRecord getNodeApprovalRecord(String processInstanceId, String bpmnNodeId);
}
