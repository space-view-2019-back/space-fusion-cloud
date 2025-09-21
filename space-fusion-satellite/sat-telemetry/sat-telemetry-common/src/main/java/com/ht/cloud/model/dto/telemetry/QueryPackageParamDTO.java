package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data

public class QueryPackageParamDTO extends QuerySatelliteDTO {

    /**
     * 包ID
     */
    @NotNull
    private String pkgCode;

    /**
     * 包数据
     */
    @NotBlank
    private String data;
}
