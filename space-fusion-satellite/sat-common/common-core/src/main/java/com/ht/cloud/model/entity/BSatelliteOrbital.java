package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BSatelliteOrbital implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * satellite表主键
     */
    private Long satelliteId;

    /**
     * 卫星两行根数代号，十进制
     */
    private String satelliteCatlogNum;

    /**
     * 历元日期，相对于2000年1月1日的积日，量化单位1天
     */
    private Integer epochDate;

    /**
     * 相应于当日零时的积秒
     */
    private Integer epochTime;

    /**
     * 半长轴，单位m
     */
    private Double semimajorAxis;

    /**
     * 偏心率
     */
    private Double eccentricity;

    /**
     * 倾角，单位°
     */
    private Double inclination;

    /**
     * 升交点赤经，单位°
     */
    private Double raan;

    /**
     * 近地点幅角，单位°
     */
    private Double argumentOfPeriapsis;

    /**
     * 平近点角，单位°
     */
    private Double meanAnomaly;

    /**
     * 轨道周期，单位min
     */
    private Double orbitalPeriod;

    /**
     * 轨道周期变化率，单位s/天
     */
    private Double orbitalPeriodChangeRate;

    /**
     * 远地点地心距，单位m
     */
    private Double apogeeGeocentricDistance;

    /**
     * 近地点地心距，单位m
     */
    private Double periapsisGeocentricDistance;
    /**
     * 入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime insertTime;
}
