package com.sf.api.dto.space;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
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
