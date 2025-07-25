package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RemoveQueueInstructionDTO extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;

    /**
     * 指令ID
     */
    @NotNull
    private Long dataId;

}