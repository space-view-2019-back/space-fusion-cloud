package com.ht.cloud.model.dto.task;

import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class BatchSaveTelemetryInsDTO extends QuerySatelliteDTO {

    @NotNull(message = "圈次ID必填")
    private Long telemetryPlanId;

    @NotEmpty(message = "圈次指令必填")
    private List<RTelemetryPlanInstruction> instructionList;
}
