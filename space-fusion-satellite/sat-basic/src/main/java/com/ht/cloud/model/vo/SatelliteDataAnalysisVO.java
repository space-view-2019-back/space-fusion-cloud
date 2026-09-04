package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 卫星数据分析结果
 */
@Data
public class SatelliteDataAnalysisVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 单颗卫星的数传量序列
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SatelliteVolume implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 卫星名称（中文）
         */
        private String satelliteName;

        /**
         * 按时间粒度汇总的数传量序列
         */
        private List<VolumePoint> points;
    }

    /**
     * 数传量数据点
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VolumePoint implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 时间标签（日/周：yyyy-MM-dd，月：yyyy-MM）
         */
        private String date;

        /**
         * 数传量，单位 GB
         */
        private Double volumeGb;
    }

    /**
     * 卫星任务统计结果
     */
    @Data
    public static class TaskStatisticsResult implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 各卫星任务统计
         */
        private List<SatelliteTaskStat> satelliteStats;

        /**
         * 合计行
         */
        private SatelliteTaskStat total;
    }

    /**
     * 单颗卫星的任务统计
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SatelliteTaskStat implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 卫星名称（中文）
         */
        private String satelliteName;

        /**
         * 计划测控任务数
         */
        private Integer plannedTelemetryCount;

        /**
         * 成功测控任务数（实际开始时间非空）
         */
        private Integer successTelemetryCount;

        /**
         * 计划数传任务数
         */
        private Integer plannedTransmissionCount;

        /**
         * 成功数传任务数（描述不含"失败"）
         */
        private Integer successTransmissionCount;

        /**
         * 载荷任务数（成像任务）
         */
        private Integer payloadTaskCount;

        /**
         * 服务商
         */
        private String provider;
    }
}
