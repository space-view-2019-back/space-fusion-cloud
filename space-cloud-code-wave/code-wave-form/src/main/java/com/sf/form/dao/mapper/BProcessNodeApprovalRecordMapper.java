package com.sf.form.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.form.model.entity.BProcessNodeApprovalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 流程节点审批记录Mapper
 *
 * @author system
 * @since 2025-01-16
 */
@Mapper
public interface BProcessNodeApprovalRecordMapper extends BaseMapper<BProcessNodeApprovalRecord> {
    
    /**
     * 根据流程实例ID查询节点审批记录
     */
    List<BProcessNodeApprovalRecord> selectByProcessInstanceId(@Param("processInstanceId") String processInstanceId);
    
    /**
     * 根据流程实例ID和BPMN节点ID查询审批记录
     */
    BProcessNodeApprovalRecord selectByProcessInstanceIdAndBpmnNodeId(
        @Param("processInstanceId") String processInstanceId, 
        @Param("bpmnNodeId") String bpmnNodeId
    );
    
    /**
     * 批量插入节点审批记录
     */
    int batchInsert(@Param("records") List<BProcessNodeApprovalRecord> records);
}
