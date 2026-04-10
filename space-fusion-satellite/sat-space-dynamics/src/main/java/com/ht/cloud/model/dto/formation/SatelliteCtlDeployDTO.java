package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class CtlDeployDTO {

    /**
     * 当前卫星
     */
    private Long localSatelliteId;
    /**
     * 基准卫星
     */
    private Long   basicSatelliteId;

    /**
     * 相对升交点赤经
     */
    private double deltaRAANRef;


    
    private OrbitControlPlanConfig planConfig;
}
