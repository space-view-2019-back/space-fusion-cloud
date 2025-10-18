package com.sf.form.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程表
 * 存储流程的基本信息
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("b_wave_process")
public class BWaveProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统ID
     */
    @TableField("system_id")
    private Long systemId;

    /**
     * 流程版本ID
     */
    @TableField("process_version_id")
    private Long processVersionId;

    /**
     * 流程标题
     */
    @TableField("title")
    private String title;

    /**
     * 流程状态
     * 0-待处理, 1-进行中, 2-已完成, 3-已取消
     */
    @TableField("process_status")
    private SfProcessStatusEnum processStatus;

    /**
     * 处理的节点序号
     * 为空代表完成
     */
    @TableField("handle_sequence")
    private Integer handleSequence;

    /**
     * 引用ID
     * 引用表单ID
     */
    @TableField("ref_id")
    private Long refId;

    /**
     * 引用信息JSON
     * 表单数据
     */
    @TableField("ref_info")
    private String refInfo;

    /**
     * 流程发起时生成的卡片数据
     */
    @TableField("card_data")
    private String cardData;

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
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 提交的节点参数
     */
    private String submitNodeLinkInfo;
}
