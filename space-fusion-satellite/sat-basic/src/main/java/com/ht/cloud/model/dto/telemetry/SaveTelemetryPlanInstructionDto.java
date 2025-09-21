package com.ht.cloud.model.dto.telemetry;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-26
 */
@Data
public class SaveTelemetryPlanInstructionDto extends QuerySatelliteDTO {


    /**
     * 圈次指令
     */
    private Long id;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    @NotNull
    private InstructionTypeEnum instructionType;

    /**
     * 指令内容
     */
    @NotNull
    private String content;

    /**
     * 若为直接/间接指令，则填对应b_instruction表中id
     */
    private Long instructionId;

    /**
     * 指令描述
     */
    private String description;

    /**
     * 上注指令的遥测圈次id
     */
    private Long telemetryPlanId;

    public RTelemetryPlanInstruction tranTelEty() {
        RTelemetryPlanInstruction telemetryPlanInstruction = new RTelemetryPlanInstruction(id, instructionType, content, instructionId, description, telemetryPlanId, getSatelliteId());
        telemetryPlanInstruction.setTaskId(telemetryPlanId);
        telemetryPlanInstruction.setTaskType(TaskTypeEnum.TELEMETRY_PLAN);
        return telemetryPlanInstruction;
    }
}




