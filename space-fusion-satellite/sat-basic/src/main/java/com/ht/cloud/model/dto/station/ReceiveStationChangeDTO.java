package com.ht.cloud.model.dto.station;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class ReceiveStationChangeDTO extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    private Long telemetryPlanId;

    /**
     * 战点ID
     */
    private Long stationId;

}
