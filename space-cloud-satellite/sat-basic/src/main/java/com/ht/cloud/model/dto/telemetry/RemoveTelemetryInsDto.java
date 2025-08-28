package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RemoveTelemetryInsDto extends QuerySatelliteDTO {

    /**
     * 圈次指令ID
     */
    @NotNull
    private Long insId;


}
