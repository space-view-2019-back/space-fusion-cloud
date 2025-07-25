package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuerySatelliteDTO {

    /**
     * 卫星ID
     */

    @NotNull
    private Long satelliteId;

}
