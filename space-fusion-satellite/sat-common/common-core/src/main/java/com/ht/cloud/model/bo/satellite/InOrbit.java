package com.ht.cloud.model.bo.satellite;


import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * 在轨参数，用于存储卫星在轨参数信息。
 */
@Data
public class InOrbit {

    /**
     * TLE编码
     */
    private String tleCode = StrUtil.EMPTY;

    /**
     * 国内编码
     */
    private String domesticCode = StrUtil.EMPTY;

    /**
     * 轨道描述
     */
    private String orbitDescription = StrUtil.EMPTY;

    /**
     * 任务高度
     */
    private double missionAltitude = 0.0;

    /**
     * 预估任务高度临界启动阈值
     */
    private double missionAltitudeThreshold = 0.0;

    /**
     * 寿命高度
     */
    private double lifeAltitude = 0.0;

    /**
     * 预估寿命临界启动阈值
     */
    private double lifeAltitudeThreshold = 0.0;
}
