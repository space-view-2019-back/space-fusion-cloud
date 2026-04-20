package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.FactoryParameters;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class SatelliteManualDeployDTO {

    /**
     * 相对升交点赤经
     */
    @NotNull
    private double deltaRAANRef;
    /**
     *  相对相位
     */
    @NotNull
    private double deltaArgOfLatRef;

    //轨控策略
    @NotNull
    private OrbitControlPlanConfig localControlConfig;

    //轨控配置
    @NotNull
    private OrbitControlConfig orbitControlConfig;


    //基准星轨道
    @NotNull
    private BAlnesMeanOrbit basicOrbit;

    //本星轨道
    @NotNull
    private BAlnesMeanOrbit localOrbit;

   public   OrbitControllerConditionDTO transDTO( Long orbitCtlId, Long stationId){
        OrbitControllerConditionDTO dto = new OrbitControllerConditionDTO();
        dto.setBasicOrbit(basicOrbit);
        dto.setLocalOrbit(localOrbit);
        SatelliteCtlDeployDTO ctlDeployDTO  = new SatelliteCtlDeployDTO(
               deltaRAANRef  ,deltaArgOfLatRef
               ,localControlConfig,orbitControlConfig,orbitCtlId,stationId);
       dto.setCtlDeployDTO(ctlDeployDTO);
        return dto;
    }

}
