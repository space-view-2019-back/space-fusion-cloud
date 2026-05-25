package com.ht.cloud.model.vo.emposat;

import lombok.Data;

/**
 * 外部推送轨道瞬根/TLE接口响应VO
 */
@Data
public class OrbitResultVO {

    /**
     * 接收响应码，成功200，失败为400、500等
     */
    private Integer code;

    /**
     * 响应说明，响应失败时返回失败原因
     */
    private String resultMsg;

    /**
     * 成功标识，成功true，失败false
     */
    private String isSuccess;

    /**
     * 返回信息
     */
    private OrbitData data;

    @Data
    public static class OrbitData {

        /** 卫星ID */
        private String sateId;

        /** 卫星中文名 */
        private String sateName;

        /** 卫星英文名 */
        private String sateEname;

        /** 是否正在机动，0-否；1-是 */
        private String isManeuver;

        /** norad编号 */
        private String norad;

        /**
         * 轨道类型，可选值：
         * 1-定轨瞬根、2-定轨转换tle、3-外部推送瞬根、
         * 4-外部推送tle、5-网站下载瞬根、6-网站下载tle
         */
        private String orbitType;

        /** TLE数据行0 */
        private String tle0;

        /** TLE数据行1 */
        private String tle1;

        /** TLE数据行2 */
        private String tle2;

        /** 瞬根历元时间，UTC时间 */
        private String epoch;

        /** 半长轴 */
        private Double a;

        /** 偏心率 */
        private Double e;

        /** 倾角 */
        private Double i;

        /** 升交点赤经 */
        private Double raan;

        /** 近地点幅角 */
        private Double pa;

        /** 平近点角 */
        private Double ma;

        /** 大气阻尼系数 */
        private Double cd;

        /** 太阳光压系数 */
        private Double cr;

        /** 等效迎风面积，单位m² */
        private Double sd;

        /** 太阳光压面积，单位m² */
        private Double sr;

        /** 卫星质量，单位kg */
        private Double mass;

        /** 是否是电推，0-否；1-是 */
        private String isEle;

        /** 是否在轨，可选值：1-离轨、2-在轨、3-待入轨 */
        private String isWork;

        /** 周期，单位min */
        private Double period;

        /** 近地点高度，单位km */
        private Double perigee;

        /** 远地点高度，单位km */
        private Double apogee;
    }
}
