package com.ht.cloud.model.dto.satellite;

import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SatelliteExpInfo {

    /**
     * 轨控参数
     */
    private OrbitControlConfig orbitControlConfig;

    /**
     * 在轨参数
     */
    private InOrbit inOrbit;

    /**
     * 出厂参数
     */
    private FactoryParameters factoryParameters;

}
