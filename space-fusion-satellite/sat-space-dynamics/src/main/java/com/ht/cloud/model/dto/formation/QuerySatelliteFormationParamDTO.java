package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 卫星相对参数 列表查询 DTO
 * 各字段均为可选，用于条件过滤
 */
@Data
@NoArgsConstructor
public class QuerySatelliteFormationParamDTO {

    /**
     * 目标卫星ID
     */
    private Long satelliteId;

    /**
     * 参考卫星ID
     */
    private Long refSatelliteId;

    /**
     * 类型：0-相对相位，1-相对升交点赤经
     */
    private SatelliteFormationParamTypeEnum type;
}
