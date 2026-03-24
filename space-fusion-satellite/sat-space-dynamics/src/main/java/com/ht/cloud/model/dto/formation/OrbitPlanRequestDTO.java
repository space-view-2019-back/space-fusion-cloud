package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.enums.DeployStageEnum;
import lombok.Data;

/**
 * 轨控自动规划请求 DTO
 */
@Data
public class OrbitPlanRequestDTO {

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 规划类型 (例如：1-常规升轨, 2-相位精控)
     */
    private DeployStageEnum planType;

    /**
     * 自动规划时长 (单位：小时 h)
     */
    private Integer autoPlanDuration;

    /**
     * 规划条件
     */
    private PlanConditions planConditions;

    /**
     * 规划条件参数模块
     */
    @Data
    public static class PlanConditions {

        /**
         * 推力 (Thrust, 单位通常为 N 或 mN)
         */
        private Integer thrust;

        /**
         * 比冲 (Specific Impulse, 单位通常为 s)
         */
        private Integer specificImpulse;

        /**
         * 控前剩余燃料 (Remaining Fuel, 单位通常为 kg)
         */
        private Integer remainFuel;

        /**
         * 单次连续点火最大时长 (Max Ignition Duration, 单位通常为 s 或 min)
         */
        private Integer maxIgnitionDuration;

        /**
         * 每日点火最多圈数 (Max Ignition Orbits Per Day)
         */
        private Integer maxIgnOrbitsPerDay;

        /**
         * 电推启动延时 (Electric Propulsion Startup Delay, 单位通常为 s 或 min)
         */
        private Integer epStartupDelay;

        /**
         * 地影规避时长 (Eclipse/Shadow Avoidance Duration, 单位通常为 s 或 min)
         */
        private Integer shadowAvoidanceDuration;

        /**
         * 首控圈号 (First Control Orbit Number)
         */
        private Integer firstControlOrbit;

        /**
         * 备注 (Remarks)
         */
        private String remarks;
    }
}
