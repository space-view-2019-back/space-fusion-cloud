package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QueryAnySatelliteDTO {

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 菜单ID
     */
    @NotNull
    private Long menuId;

}
