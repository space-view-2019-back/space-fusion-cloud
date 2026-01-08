package com.ht.cloud.model.dto.orbit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "查询升交点赤经配置请求参数")
@Data

public class QuerySatelliteDegConfigDTO {

    @Schema(description = "卫星ID集合")
    /**
     * 卫星ID集合
     */
    private List<Long> satelliteIds ;

    @Schema(description = "基准卫星ID", example = "1")
    /**
     *  基准卫星
     */
    private Long  refSatelliteId ;

    @Schema(description = "虚拟基准卫星ID", example = "2")
    /**
     *  虚拟基准卫星
     */
    private Long  refVirSatelliteId ;

}
