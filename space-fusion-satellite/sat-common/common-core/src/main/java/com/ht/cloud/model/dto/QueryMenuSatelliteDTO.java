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
     * 类型： 9-轨控  8-图像处理
     */
    private Integer type;

    /**
     * 是否显示全部卫星
     */
    private boolean allSat;

}
