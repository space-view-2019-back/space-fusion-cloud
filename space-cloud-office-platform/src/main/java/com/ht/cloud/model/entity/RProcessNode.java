package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.NodeApplyEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.sf.core.model.enums.SfNodeApplyEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_process_node")
public class RProcessNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程ID
     */
    private Long processId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 节点状态：	1-流程中	2-拒绝	3-完成';
     */
    private ProcessStatusEnum nodeStatus;

    /**
     * 审批类型：0-会签 1-或签
     */
    private SfNodeApplyEnum applyType;

    /**
     * 节点确认信息[Json]
     */
    private String confirmInfo;

    /**
     * 是否发送卡片
     */
    private boolean sendCard;

    /**
     * 序号
     */
    private Integer sequence;

    /**
     * 处理人
     */
    private Long handleBy;

    /**
     * 处理时间
     */
    private LocalDateTime handleAt;

    /**
     * 描述
     */
    private String description;

    /**
     * 自动审批
     */
    private Boolean autoApply;

    public RProcessNode(Long processId, String nodeName, SfNodeApplyEnum applyType, Integer sequence, Long handleBy) {
        this.id = IdUtil.getSnowflakeNextId();
        this.processId = processId;
        this.nodeName = nodeName;
        this.nodeStatus = ProcessStatusEnum.UN_START;
        this.sequence = sequence;
        this.handleBy = handleBy;
        this.applyType = applyType;
    }

    public boolean isFirstSeq(){
        return sequence == 1;
    }

}
