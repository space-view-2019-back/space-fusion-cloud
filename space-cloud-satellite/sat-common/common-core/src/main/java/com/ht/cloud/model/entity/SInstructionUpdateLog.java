package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-03-02
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SInstructionUpdateLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令ID
     */
    private Long insId;

    /**
     * satellite表id
     */
    private Long satelliteId;

    /**
     * 指令状态
     */
    private ApplyStatus insStatus;

    /**
     * 操作状态
     */
    private OperateType operateType;

    /**
     * 之前值
     */
    private String beforeInsInfo;

    /**
     * 之后值
     */
    private String afterInsInfo;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 审核人
     */
    private String applyInfo;

    /**
     * 审核人
     */
    private String verifyInfo;

    /**
     * 审批发起人
     */
    private Long commitUserId;

    private Long versionId;

    private boolean complete;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

}
