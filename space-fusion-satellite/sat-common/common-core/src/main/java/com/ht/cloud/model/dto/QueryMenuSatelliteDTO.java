package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QueryMenuSatelliteDTO {
    /**
     * 菜单ID
     */
    @NotNull
    private Long menuId;

    /**
     * 类型： 9-轨控
     */
    private Integer type;

    /**
     * 是否管理虚拟星座
     */
    private boolean manage;

}
