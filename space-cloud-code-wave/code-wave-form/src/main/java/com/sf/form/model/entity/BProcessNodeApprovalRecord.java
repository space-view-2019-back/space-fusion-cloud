package com.sf.form.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sf.form.model.enums.NodeApprovalRecordStatusEnum;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 流程节点审批记录表
 * 用于记录每个BPMN节点的审批状态（同意/拒绝）
 *
 * @author system
 * @since 2025-01-16
 */
@Data
@TableName("b_process_node_approval_record")
public class BProcessNodeApprovalRecord {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    
    @TableField("process_instance_id")
    private String processInstanceId;
    
    @TableField("bpmn_node_id")
    private String bpmnNodeId;
    
    @TableField("ding_talk_node_id")
    private String dingTalkNodeId;
    
    @TableField("node_name")
    private String nodeName;
    
    @TableField("node_type")
    private String nodeType;
    
    @TableField("approval_status")
    private NodeApprovalRecordStatusEnum approvalStatus;
    
    @TableField("approver_id")
    private String approverId;
    
    @TableField("approver_name")
    private String approverName;
    
    @TableField("approval_time")
    private LocalDateTime approvalTime;
    
    @TableField("approval_comment")
    private String approvalComment;
    
    @TableField("create_time")
    private LocalDateTime createTime;
    
    @TableField("update_time")
    private LocalDateTime updateTime;
    
    @TableField("create_by")
    private String createBy;
    
    @TableField("update_by")
    private String updateBy;
    
    @TableField("deleted")
    @TableLogic
    private Integer deleted;
}
