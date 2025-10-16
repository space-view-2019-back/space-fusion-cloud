package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sf.form.dao.mapper.BProcessNodeApprovalRecordMapper;
import com.sf.form.model.entity.BProcessNodeApprovalRecord;
import com.sf.form.model.enums.NodeApprovalRecordStatusEnum;
import com.sf.form.service.BProcessNodeApprovalRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 流程节点审批记录服务实现
 *
 * @author system
 * @since 2025-01-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProcessNodeApprovalRecordServiceImpl implements BProcessNodeApprovalRecordService {
    
    private final BProcessNodeApprovalRecordMapper mapper;
    
    @Override
    @Transactional
    public void recordNodeApproval(String processInstanceId, String bpmnNodeId,
                                   String dingTalkNodeId, String nodeName, String nodeType,
                                   NodeApprovalRecordStatusEnum approvalStatus, String approverId,
                                   String approverName, String comment) {
        
        log.info("记录节点审批结果 - 流程实例ID: {}, BPMN节点ID: {}, 审批状态: {}", 
                processInstanceId, bpmnNodeId, approvalStatus.getStatus());
        
        BProcessNodeApprovalRecord record = new BProcessNodeApprovalRecord();
        record.setProcessInstanceId(processInstanceId);
        record.setBpmnNodeId(bpmnNodeId);
        record.setDingTalkNodeId(dingTalkNodeId);
        record.setNodeName(nodeName);
        record.setNodeType(nodeType);
        record.setApprovalStatus(approvalStatus);
        record.setApproverId(approverId);
        record.setApproverName(approverName);
        record.setApprovalComment(comment);
        record.setApprovalTime(LocalDateTime.now());
        record.setCreateBy(approverId);
        record.setUpdateBy(approverId);
        
        // 先删除已存在的记录（软删除）
        BProcessNodeApprovalRecord existingRecord = mapper.selectOne(
            new QueryWrapper<BProcessNodeApprovalRecord>()
                .eq("process_instance_id", processInstanceId)
                .eq("bpmn_node_id", bpmnNodeId)
                .eq("deleted", 0)
        );
        
        if (existingRecord != null) {
            existingRecord.setDeleted(1);
            existingRecord.setUpdateBy(approverId);
            existingRecord.setUpdateTime(LocalDateTime.now());
            mapper.updateById(existingRecord);
        }
        
        // 插入新记录
        mapper.insert(record);
        
        log.info("节点审批结果记录成功 - 记录ID: {}", record.getId());
    }
    
    @Override
    @Transactional
    public void batchRecordNodeApproval(List<BProcessNodeApprovalRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        
        log.info("批量记录节点审批结果 - 记录数量: {}", records.size());
        
        for (BProcessNodeApprovalRecord record : records) {
            record.setCreateTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
        }
        
        mapper.batchInsert(records);
        
        log.info("批量记录节点审批结果成功");
    }
    
    @Override
    public List<BProcessNodeApprovalRecord> getNodeApprovalRecords(String processInstanceId) {
        return mapper.selectByProcessInstanceId(processInstanceId);
    }
    
    @Override
    public BProcessNodeApprovalRecord getNodeApprovalRecord(String processInstanceId, String bpmnNodeId) {
        return mapper.selectByProcessInstanceIdAndBpmnNodeId(processInstanceId, bpmnNodeId);
    }
}
