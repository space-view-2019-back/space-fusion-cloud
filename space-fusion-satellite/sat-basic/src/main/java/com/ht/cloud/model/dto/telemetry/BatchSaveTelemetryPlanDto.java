package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class BatchSaveTelemetryPlanDto extends QuerySatelliteDTO {

    @NotEmpty
    private List<SaveTelemetryPlanDto> telemetryPlanDtoList;

}
