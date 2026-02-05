package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class STelemetryPlanInstructionLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令原始状态
     */
    private InstructionStatusEnum oldValue;

    /**
     * 指令原始描述
     */
    private String oldDesc;

    /**
     * 指令当前状态
     */
    private InstructionStatusEnum newValue;

    /**
     * 指令当前描述
     */
    private String newDesc;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private LocalDateTime satelliteTime;

    /**
     * 插入时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private LocalDateTime insertTime;

    /**
     * r_telemetry_plan_instruction表id
     */
    private Long instructionId;

    /**
     * b_telemetry_plan表id
     */
    private Long telemetryPlanId;

    /**
     * b_satellite表id
     */
    private Long satelliteId;


    /*========================以下为自定义参数========================*/
    /**
     * s_telemetry_plan_instruction_log表中instruction_id对应的实体
     */
    @TableField(exist = false)
    private RTelemetryPlanInstruction planInstruction;

}
