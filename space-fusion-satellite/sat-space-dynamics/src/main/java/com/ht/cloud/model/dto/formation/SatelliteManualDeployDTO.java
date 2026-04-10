package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class SatelliteCtlDeployDTO {
    /**
     * 基准卫星
     */
    private Long basicSatelliteId;


    /*=============以下都为本星参数============*/

    /**
     * 当前卫星
     */
    private Long localSatelliteId;


    /**
     * 相对升交点赤经
     */
    private double deltaRAANRef;

    /**
     *  相对相位
     */
    private double deltaArgOfLatRef;

    //是自动动计算
    private boolean autoCalc;

    //轨控策略
    @NotNull
    private OrbitControlPlanConfig localControlConfig;


    //轨控配置
    @NotNull
    private OrbitControlConfig orbitControlConfig;

    /**
     *  轨控计划ID
     */
    private Long  orbitCtlId;

    public SatelliteCtlDeployDTO(Long localSatelliteId,Long  orbitCtlId) {
        this.localSatelliteId = localSatelliteId;
        this.orbitCtlId = orbitCtlId;
    }
}
