package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 首圈轨道变化量（日）统计表
 * </p>
 *
 * @author Wh
 * @since 2026-10-19
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_alnes_orbit_change")
public class BAlnesOrbitChange implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 遥测圈次ID（首圈入境来源，溯源用）
     */
    private Long telemetryPlanId;

    /**
     * 轨控规划记录ID（溯源用）
     */
    private Long orbitCtlId;

    /**
     * 生成日期
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime generateAt;

    /**
     * 平根对应的星上时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime satelliteAt;

    /**
     * 上一圈平根ID（基线来源，溯源用）
     */
    private Long lastMeanOrbitId;

    /**
     * 上一圈轨道高度，单位 km（首圈无上一圈平根时为空）
     */
    private Double lastOrbitHeight;

    /**
     * 当前轨道高度，单位 km
     */
    private Double currentOrbitHeight;

    /**
     * 轨道变化量，单位 km（当前轨道高度 - 上一轨道高度）
     */
    private Double orbitHeightChange;

    /**
     * 近地点高度，单位 km
     */
    private Double perigeeHeight;

    /**
     * 远地点高度，单位 km
     */
    private Double apogeeHeight;

    /**
     * 远地点高度差，单位 km（远地点高度 - 近地点高度）
     */
    private Double apogeePerigeeDiff;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createAt;

    @TableField(exist = false)
    private String satelliteName;
}
