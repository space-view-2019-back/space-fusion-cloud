package com.ht.cloud.model.dto.orbit;

import lombok.Data;

import java.util.List;

@Data

public class QuerySatelliteDegConfigDTO {

    /**
     * 卫星ID集合
     */
    private List<Long> satelliteIds ;

    /**
     *  基准卫星
     */
    private Long  refSatelliteId ;

    /**
     *  虚拟基准卫星
     */
    private Long  refVirSatelliteId ;

}
