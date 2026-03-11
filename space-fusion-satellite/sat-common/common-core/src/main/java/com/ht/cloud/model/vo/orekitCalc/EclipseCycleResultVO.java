package com.ht.cloud.model.vo.orekitCalc;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 卫星地影周期查询结果VO
 */
@Data
public class EclipseCycleResultVO {

    /**
     * 最早进入地影时间（UTC+8）
     */
    private LocalDateTime earliestEnterShadow;

    /**
     * 最晚离开地影时间（UTC+8）
     */
    private LocalDateTime latestExitShadow;

    /**
     * 轨道切片列表，每个元素对应一圈的时间范围和理论阳照时长
     * 供能量平衡算法（PastDayEnergyBalanceCalculator）使用
     */
    private List<OrbitSliceVO> orbitSlices;

    /**
     * 单圈轨道切片数据
     */
    @Data
    public static class OrbitSliceVO {

        /**
         * 圈次编号（从1开始）
         */
        private int orbitNo;

        /**
         * 本圈起始时间（上一圈出影时间，第1圈为查询起始时间）
         */
        private LocalDateTime start;

        /**
         * 本圈结束时间（本圈出影时间）
         */
        private LocalDateTime end;

        /**
         * 本圈理论阳照时长（秒），即从本圈起始到本圈进影的时长
         */
        private long theoreticalSunlitSeconds;
    }
}
