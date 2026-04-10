package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class SatelliteVirtualManualDeployDTO {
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
;

    //基准星轨道
    @NotNull
    private BAlnesMeanOrbit virtualBasicOrbit;

    //本星轨道
    @NotNull
    private BAlnesMeanOrbit virtualLocalOrbit;

}
