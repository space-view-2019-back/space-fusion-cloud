package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryTelemetryInsDto extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long planId;


}
