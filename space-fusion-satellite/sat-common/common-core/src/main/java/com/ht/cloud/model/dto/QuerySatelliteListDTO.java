package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class QuerySatelliteListDTO {

    /**
     * 星座ID
     */
    private Long constellationId;


    /**
     * 卫星名称
     */
    private String cnName;

    /**
     * 是否管理
     */
    private boolean manage;

}
