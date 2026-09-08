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
}
