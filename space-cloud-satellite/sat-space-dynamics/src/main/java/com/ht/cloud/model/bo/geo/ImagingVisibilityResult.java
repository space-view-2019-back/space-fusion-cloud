package com.ht.cloud.model.bo.geo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.utils.OpenWeatherUtil;
import com.ht.cloud.utils.geojson.GeoToolsUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Geometry;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-09-15
 **/

@Slf4j
@Data
public class ImagingVisibilityResult {
    /**
     * 预计开始时间（UTC+8）
     */
    private LocalDateTime startTime;

    /**
     * 预计结束时间（UTC+8）
     */
    private LocalDateTime endTime;

    /**
     * 预计时长（秒）
     */
    private Long duration;

    /**
     * 成像开始区域的特征
     */
    @JsonIgnore
    private Geometry startAreaGeometry;

    /**
     * 成像开始区域的GeoJson字符串
     */
    private String startAreaGeoJson;

    /**
     * 成像结束区域的特征
     */
    @JsonIgnore
    private Geometry endAreaGeometry;

    /**
     * 成像结束区域的GeoJson字符串
     */
    private String endAreaGeoJson;

    /**
     * 可见区域的特征
     */
    @JsonIgnore
    private Geometry visibleAreaGeometry;

    /**
     * 可见区域的GeoJson字符串
     */
    private String visibleAreaGeoJson;

    /**
     * 升轨还是降轨
     */
    private Boolean ascendingFlag;

    /**
     * 云量数据
     */
    private OpenWeatherUtil.CloudData cloudData;

    /**
     * 太阳信息
     */
    private PointSolarInfo pointSolarInfo;

    public void setStartAreaGeometry(Geometry startAreaGeometry) {
        this.startAreaGeometry = startAreaGeometry;
        this.startAreaGeoJson = GeoToolsUtil.toFeatureGeoJson(startAreaGeometry);
    }

    public void setEndAreaGeometry(Geometry endAreaGeometry) {
        this.endAreaGeometry = endAreaGeometry;
        this.endAreaGeoJson = GeoToolsUtil.toFeatureGeoJson(endAreaGeometry);
    }

    public void setVisibleAreaGeometry(Geometry visibleAreaGeometry) {
        this.visibleAreaGeometry = visibleAreaGeometry;
        this.visibleAreaGeoJson = GeoToolsUtil.toFeatureGeoJson(visibleAreaGeometry);
    }
}
