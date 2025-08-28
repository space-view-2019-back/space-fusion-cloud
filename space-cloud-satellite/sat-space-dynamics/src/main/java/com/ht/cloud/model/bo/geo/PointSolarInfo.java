package com.ht.cloud.model.bo.geo;

import cn.hutool.core.util.NumberUtil;
import lombok.Data;

import java.math.RoundingMode;

/**
 * @program: sat-manager-cloud
 * @description: 对于某目标点的太阳信息（太阳位置、太阳高度角、太阳方位角）
 * @author: JiachengLai
 * @create: 2022-04-22
 **/

@Data
public class PointSolarInfo {

    /**
     * abscissa of the vector
     */
    private Double x;

    /**
     * ordinate of the vector
     */
    private Double y;

    /**
     * height of the vector
     */
    private Double z;

    /**
     * 太阳高度角（°）
     */
    private Double altitude;

    /**
     * 太阳方位角（°）
     */
    private Double azimuth;

    public void setAltitude(Double altitude) {
        this.altitude = NumberUtil.round(altitude, 2, RoundingMode.FLOOR).doubleValue();
    }

    public void setAzimuth(Double azimuth) {
        this.azimuth = NumberUtil.round(azimuth, 2, RoundingMode.FLOOR).doubleValue();
    }
}
