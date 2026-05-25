package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AiReportParamExtDTO extends QuerySatelliteDTO {

    @NotBlank
    private String reportDemo;

}
