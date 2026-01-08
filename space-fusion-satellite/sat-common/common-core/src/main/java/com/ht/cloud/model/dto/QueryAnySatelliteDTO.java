package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QueryAnySatelliteDTO {

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 菜单ID
     */

    private Long menuId;

}
