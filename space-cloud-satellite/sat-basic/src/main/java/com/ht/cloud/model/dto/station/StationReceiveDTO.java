package com.ht.cloud.model.dto.station;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class StationReceiveDTO extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;

}
