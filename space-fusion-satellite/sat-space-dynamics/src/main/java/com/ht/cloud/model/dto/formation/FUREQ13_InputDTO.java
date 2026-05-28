package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.FactoryParameters;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orekit.utils.Constants;

import java.time.LocalDateTime;

/**
 * FUREQ13 单批次轨控点火时刻计算输入参数封装
 * 对应文档：space-fusion-satellite/md/111.md 表19
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FUREQ13_InputDTO {

    // ==================== 复用现有结构 ====================

    /**
     * 本星当前轨道平根（TOD）
     */
    private BAlnesMeanOrbit localOrbit;


    /**
     * 标称轨道平根（TOD）
     */
    private BAlnesMeanOrbit refOrbit;

    /**
     * 轨控计划配置
     */
    private OrbitControlPlanConfig planConfig;

    /**
     * 轨控参数配置
     */
    @NotNull
    private OrbitControlConfig controlConfig;

    /**
     * 出厂参数
     */
    private FactoryParameters factoryParameters;


    /**
     * 轨道初值历元时 Ept_0 (BJT)
     * 该批次首次有效过站末时刻
     * 对应：表19-序号2
     */
    private LocalDateTime epochTime;

    /**
     * 指令上注时机 t_CMD (BJT)
     * 对应：式43
     */
    private LocalDateTime commandUploadTime;


    /**
     *  升轨信息 ，相位精控用
     */
    private FUREQ9_OrbitRaiseTimeResult fureq9_orbitRaiseTimeResult;



    // ==================== 新增参数 ====================


    /**
     * 每秒半长轴变化量 Δā_1s (m/s)
     * 来自：FUREQ8计算结果
     */
    private double smaChangePerSec;

    /**
     * 每秒燃料消耗量 ΔM_fuel1s (g/s)
     * 来自：FUREQ8计算结果
     */
    private double fuelConsumptionPerSec;


    /**
     * 待升轨量 Δā_m (m)
     * 目标半长轴与当前半长轴之差
     */
    private double deltaAm;

    /**
     * 升轨控制周期内最大许用升轨量因子 p
     * 默认为1.0
     */
    @Builder.Default
    private double maxRaiseFactor = 1.0;


    public FUREQ13_InputDTO(BAlnesMeanOrbit localOrbit, OrbitControlPlanConfig planConfig, OrbitControlConfig controlConfig, FactoryParameters factoryParameters, LocalDateTime epochTime, LocalDateTime commandUploadTime) {
        this.localOrbit = localOrbit;
        this.planConfig = planConfig;
        this.controlConfig = controlConfig;
        this.factoryParameters = factoryParameters;
        this.epochTime = epochTime;
        this.commandUploadTime = commandUploadTime;
        this.maxRaiseFactor = 1.0;  // @Builder.Default 仅对 Builder 生效，自定义构造需显式赋值
    }

    public void calcFUREQ8(){

        double m =  factoryParameters.getSatelliteTotalWeight() ,dt = SatelliteFormationUtil.calculateOrbitPeriodM(localOrbit.getSemiMajorAxisM());
        double dv = controlConfig.getThrust() /1000* dt/m; // m/s
        double da = 2 * localOrbit.getSemiMajorAxisM() * Math.sqrt(localOrbit.getSemiMajorAxisM()/SatelliteFormationUtil.MU) * dv;
        fuelConsumptionPerSec =  controlConfig.getThrust() / controlConfig.getSpecificImpulse()/ OrbitUtil.G;
        smaChangePerSec = da/dt;
    }
}