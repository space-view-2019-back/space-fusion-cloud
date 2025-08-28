package com.ht.cloud.model.dto.satellite;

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
    private OrbitControl orbitControl;

    /**
     * 在轨参数
     */
    private InOrbit inOrbit;

    /**
     * 出厂参数
     */
    private FactoryParameters factoryParameters;

}
