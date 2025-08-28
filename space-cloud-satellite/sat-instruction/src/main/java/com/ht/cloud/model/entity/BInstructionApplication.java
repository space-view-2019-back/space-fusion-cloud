package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-05-24
 */
@Getter
@Setter
@TableName("b_instruction_application")
@NoArgsConstructor
public class BInstructionApplication implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 申请ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令模板ID
     */
    private Long templateId;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 8511申请ID
     */
    private Long applicationId;

    /**
     * 任务开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 任务间隔
     */
    private Integer taskDuration;

    /**
     * 任务描述
     */
    private String description;

    /**
     * 申请状态（T 同意）
     */
    private Boolean acceptStatus;

    /**
     * 申请执行描述
     */
    private String acceptDesc;

    /**
     * 模板详情
     */
    private String templateDetail;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createTime;

    /**
     * 处理人
     */
    private String handleUser;

    /**
     * 处理时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime handleTime;

    /*========虚拟字段========*/

    /**
     * 卫星名
     */
    @TableField(exist = false)
    private String sateName;

    @TableField(exist = false)
    private String templateName;

    public BInstructionApplication(Long templateId, Long satelliteId, Long applicationId, LocalDateTime startTime, Integer taskDuration, String description, String templateDetail) {
        this.templateId = templateId;
        this.satelliteId = satelliteId;
        this.applicationId = applicationId;
        this.startTime = startTime;
        this.taskDuration = taskDuration;
        this.description = description;
        this.templateDetail = templateDetail;
        this.createTime = LocalDateTime.now();
    }
}
