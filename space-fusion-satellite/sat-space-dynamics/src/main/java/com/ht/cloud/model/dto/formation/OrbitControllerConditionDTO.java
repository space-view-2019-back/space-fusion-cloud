package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.SatelliteFormationUtil;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class OrbitControllerConditionDTO {

    //基准星轨道
    private  BAlnesMeanOrbit basicOrbit;

    //本星轨道
    private  BAlnesMeanOrbit localOrbit;

    /*=============以下都为本星参数============*/
    //执行时的条件
    private SatelliteCtlDeployDTO ctlDeployDTO;

    //标称轨道
    private SatelliteFormationUtil.CalculationResult calculationResult;

    //1.如果部署阶段是升轨
//    private FUREQ9_OrbitRaiseTimeResult fureq9OrbitRaiseTimeResult;

    //轨控预报
    private  FUREQ13_OrbitControlResultDTO fureq13OrbitControlResult;

    public OrbitControllerConditionDTO(SatelliteCtlDeployDTO ctlDeployDTO, BAlnesMeanOrbit localOrbit, BAlnesMeanOrbit basicOrbit) {
        this.ctlDeployDTO = ctlDeployDTO;
        this.localOrbit = localOrbit;
        this.basicOrbit = basicOrbit;
    }

    public OrbitControllerConditionDTO copyData(BAlnesMeanOrbit nextLocalOrbit){
        return  new OrbitControllerConditionDTO(ctlDeployDTO,nextLocalOrbit,basicOrbit);
    }

    public void clearDeployDTO(){
        this.ctlDeployDTO = null;
    }

}
