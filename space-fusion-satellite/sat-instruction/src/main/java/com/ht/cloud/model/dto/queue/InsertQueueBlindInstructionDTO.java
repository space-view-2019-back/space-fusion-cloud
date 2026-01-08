package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.InsertInsCustomBlockVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InsertQueueBlindInstructionDTO extends QuerySatelliteDTO {

    /**
     * 地面站ID（用于指定地面站）
     */
    @NotNull
    private Long stationId;

    /**
     * 指令ID
     */
    private Long instructionId;

    /**
     * 数据块包装
     */
    private InsertInsCustomBlockVo dataBlock;

    public RTelemetryPlanInstruction makeEty(String description, InstructionTypeEnum insType, String content, Integer sort, Long telemetryPlanId, Long insertUserId, Long satelliteId) {
        RTelemetryPlanInstruction telemetryPlanInstruction = new RTelemetryPlanInstruction(insType, content, sort, telemetryPlanId, telemetryPlanId, insertUserId, satelliteId);
        telemetryPlanInstruction.setInstructionId(instructionId);
        telemetryPlanInstruction.setInstructionSendType(InsSendTypeEnum.MANUAL_SEND);
        telemetryPlanInstruction.setTaskType(TaskTypeEnum.TELEMETRY_PLAN);
        telemetryPlanInstruction.setDescription(description);
        return telemetryPlanInstruction;
    }

}