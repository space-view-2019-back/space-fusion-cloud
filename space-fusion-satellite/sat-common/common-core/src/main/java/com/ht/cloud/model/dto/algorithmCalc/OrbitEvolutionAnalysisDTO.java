package com.ht.cloud.model.dto.algorithmCalc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 卫星轨道演化与光照寿命分析 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrbitEvolutionAnalysisDTO {

    /**
     * 卫星ID
     */
    private Long satelliteId;


    /**
     * 计算时间点
     */
    private LocalDateTime time;

    // ================= 轨道动力学特性 =================

    /**
     * 轨道周期 (单位: s)
     */
    private Double orbitPeriod;

    /**
     * 轨道半长轴衰减率 (单位: m/天)
     */
    private Double smaDecayRate;

    /**
     * 轨道纬度幅角角速率 (单位: 度/天)
     */
    private Double argLatRate;

    /**
     * 轨道面进动速率 (单位: 度/天)
     */
    private Double precessionRate;

    /**
     * 轨道降交点地方时漂移率 (单位: 秒/天)
     */
    private Double dnLtDriftRate;

    // ================= 光照与地影特性 =================

    /**
     * 地影时长 (单位: 分钟)
     */
    private Double eclipseDuration;

    /**
     * 地影最大值 (单位: 分钟)
     */
    private Double maxEclipse;

    /**
     * 地影最小值 (单位: 分钟)
     */
    private Double minEclipse;

    /**
     * 地影平均值 (单位: 分钟)
     */
    private Double avgEclipse;

    /**
     * 连续光照时长 (单位: 天)
     */
    private Double contSunlight;

    /**
     * 最大光照时长 (单位: 天)
     */
    private Double maxSunlight;

    // ================= 寿命评估特性 =================

    /**
     * 轨道寿命 (单位: 天)
     */
    private Double orbitLifetime;

    /**
     * 任务寿命 (单位: 天)
     * 描述: 卫星有效载荷和平台设备的设计工作寿命
     */
    private Double missionLifetime;

    /**
     * 延长任务寿命 Tf1 (单位: 天)
     */
    private Double extMissionLifetime;

    /**
     * 延长轨道寿命 Tf2 (单位: 天)
     */
    private Double extOrbitLifetime;

    public OrbitEvolutionAnalysisDTO(Long satelliteId, LocalDateTime time) {
        this.satelliteId = satelliteId;
        this.time = time;
    }
}
