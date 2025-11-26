package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuerySatelliteDTO {

    /**
     * 卫星ID
     */

    @NotNull
    protected Long satelliteId;

}
