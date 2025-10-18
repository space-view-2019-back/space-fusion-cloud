package com.sf.form.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.form.model.enums.ApplyTypeEnum;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.service.IBWaveProcessNodeService;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 流程节点表
 * 存储流程节点的详细信息
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("b_wave_process_node")
public class BWaveProcessNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程ID
     */
    @TableField("process_id")
    private Long processId;

    /**
     * 节点序号
     */
    @TableField("sequence")
    private Integer sequence;

    /**
     * 缓存流程设计的流程节点ID
     */
    @TableField("cache_node_id")
    private String cacheNodeId;

    /**
     * 缓存流程设计的下一个流程节点ID
     */
    @TableField("cache_next_node_id")
    private String cacheNextNodeId;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 条件分支信息
     * 如果走的条件分支，需要填写 label+logic+value
     */
    @TableField("condition")
    private String condition;

    /**
     * 审批类型
     * 发起类型+审批类型+抄送
     */
    @TableField("approval_type")
    private DingTalkNodeTypeEnum approvalType;

    /**
     * 审批状态
     */
    @TableField("approval_status")
    private SfProcessStatusEnum approvalStatus;

    /**
     * 审批方式类型
     * 0-与签, 1-或签, 2-抄送节点, 3-依次审批
     */
    @TableField("apply_type")
    private SfNodeApplyEnum applyType;

    /**
     * 创建时间
     */
    @TableField(value = "create_at", fill = FieldFill.INSERT)
    private LocalDateTime createAt;

    /**
     * 创建人
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;

    /**
     * 更新人
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /**
     * 节点名称
     */
    @TableField("node_name")
    private String nodeName;


    /**
     * 描述
     */
    private String description;


    public boolean validNormalNode(Long loginId ,Integer handleSequence) {

        return  SfProcessStatusEnum.IN_PROGRESS.equals(approvalStatus) && loginId.equals(userId) && sequence.equals(handleSequence);

    }

    public void sendCCMsg(IBWaveProcessNodeService waveProcessNodeService,BWaveProcess process) {
        if(DingTalkNodeTypeEnum.NOTIFIER.equals(getApprovalType())){
            //###### 发送抄送消息
            waveProcessNodeService.sendNewMessage(process, Arrays.asList(this.userId));
        }
    }
}
