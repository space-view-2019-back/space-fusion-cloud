package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.SatelliteFormationUtil;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class OrbitControllerLogDTO {

    private  BAlnesMeanOrbit basicOrbit;

    private  BAlnesMeanOrbit localOrbit;

    /*=============以下都为本星参数============*/
    //执行时的条件
    private SatelliteCtlDeployDTO ctlDeployDTO;

    //标称轨道
    private SatelliteFormationUtil.CalculationResult calculationResult;

    //1.如果部署阶段是升轨
    private FUREQ9_OrbitRaiseTimeResult FUREQ9OrbitRaisingResult;


    public OrbitControllerLogDTO(SatelliteCtlDeployDTO ctlDeployDTO, BAlnesMeanOrbit localOrbit, BAlnesMeanOrbit basicOrbit) {
        this.ctlDeployDTO = ctlDeployDTO;
        this.localOrbit = localOrbit;
        this.basicOrbit = basicOrbit;
    }

}
