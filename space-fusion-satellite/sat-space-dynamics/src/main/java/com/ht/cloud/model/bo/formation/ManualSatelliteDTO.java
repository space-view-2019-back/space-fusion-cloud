package com.ht.cloud.model.bo.formation;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ManualSatelliteDTO {

    /**
     * 卫星ID
     */

    @NotNull
    protected Long satelliteId;

    /**
     * 卫星ID
     */

    @NotNull
    protected Long  telemetryPlanId;

}
