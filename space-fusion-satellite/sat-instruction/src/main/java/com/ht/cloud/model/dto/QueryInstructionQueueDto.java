package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryInstructionQueueDto extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;


}