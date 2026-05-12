package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class QuerySatellitesDTO {

    /**
     * 卫星ID
     */
    @NotEmpty
    private List<Long> satelliteIds;

    private  boolean pkg;

}
