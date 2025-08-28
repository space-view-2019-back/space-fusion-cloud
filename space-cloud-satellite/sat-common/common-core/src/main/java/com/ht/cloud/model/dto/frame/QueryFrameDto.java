package com.ht.cloud.model.dto.frame;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class QueryFrameDto extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;


    /**
     * 回放确认KEY
     */
    private String confirmKey;

    public QueryFrameDto(Long telemetryPlanId, Long satelliteId) {
        this.telemetryPlanId = telemetryPlanId;
        setSatelliteId(satelliteId);
    }

}
