package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.FactoryParameters;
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


    //轨控策略
    @NotNull
    private OrbitControlPlanConfig planControlConfig;


    //轨控配置
    @NotNull
    private OrbitControlConfig orbitControlConfig;

    //出厂参数
    @NotNull
    private FactoryParameters factoryParameters;

    /**
     *  轨控计划ID
     */
    private Long  orbitCtlId;

    /**
     * 地面站ID
     */
    private Long  stationId;

    public SatelliteCtlDeployDTO(Long localSatelliteId,Long  orbitCtlId, OrbitControlConfig orbitControlConfig,Long  stationId) {
        this.localSatelliteId = localSatelliteId;
        this.orbitControlConfig = orbitControlConfig;
        this.orbitCtlId = orbitCtlId;
        this.stationId = stationId;
    }

    public SatelliteCtlDeployDTO(double deltaRAANRef, double deltaArgOfLatRef, OrbitControlPlanConfig planControlConfig, OrbitControlConfig orbitControlConfig, Long orbitCtlId, Long stationId) {
        this.deltaRAANRef = deltaRAANRef;
        this.deltaArgOfLatRef = deltaArgOfLatRef;
        this.planControlConfig = planControlConfig;
        this.orbitControlConfig = orbitControlConfig;
        this.orbitCtlId = orbitCtlId;
        this.stationId = stationId;
    }
}
