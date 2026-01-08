package com.ht.cloud.vo;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryInstructionQueueDto {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;

}