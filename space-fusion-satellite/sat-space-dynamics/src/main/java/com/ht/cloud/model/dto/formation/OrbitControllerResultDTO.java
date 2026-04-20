package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.SatelliteFormationUtil;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class OrbitControllerResultDTO {

    //首批次轨控
    private  OrbitControllerConditionDTO firstPlan;


    //预报周期轨控
    private  OrbitControllerConditionDTO forecastPlan;

    //执行时的条件
    private SatelliteCtlDeployDTO ctlDeployDTO;


    public OrbitControllerResultDTO(SatelliteCtlDeployDTO ctlDeployDTO) {
        this.ctlDeployDTO = ctlDeployDTO;
    }
}
