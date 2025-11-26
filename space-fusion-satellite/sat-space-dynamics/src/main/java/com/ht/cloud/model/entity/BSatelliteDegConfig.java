package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_satellite_deg_config")
public class BSatelliteDegConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 基准卫星ID
     */
    private Long refSatelliteId;

    /**
     * 虚拟基准卫星ID
     */
    private Long virtualRefSatelliteId;

    /**
     * 与基准星标称相位差deg
     */
    private double refRelativeDeg;

    /**
     * 相对相位下边界deg
     */
    private double relativeLowerDeg;

    /**
     * 相对相位上边界deg
     */
    private double relativeUpperDeg;

    /**
     * 与基准星标称RAAN差deg
     */
    private double refRelativeRaanDeg;

    /**
     * 相对RAAN下边界deg
     */
    private double relativeRaanLowerDeg;

    /**
     * 相对RAAN上边界deg
     */
    private double relativeRaanUpperDeg;

    /**
     * 启用标志
     */
    private boolean enableFlag;

    /**
     * 对于最后一次解析结果的ID
     */
    private Long lastParseId;

    /**
     * 基准卫星名称
     */
    @TableField(exist = false)
    private String refSatelliteName;

    /**
     * 基准卫星名称
     */
    @TableField(exist = false)
    private String satelliteName;

    /**
     * 虚拟基准卫星名称
     */
    @TableField(exist = false)
    private String virtualRefSatelliteName;

    public BSatelliteDegConfig(double refRelativeDeg, double relativeLowerDeg, double relativeUpperDeg, double refRelativeRaanDeg, double relativeRaanLowerDeg, double relativeRaanUpperDeg) {
        this.refRelativeDeg = refRelativeDeg;
        this.relativeLowerDeg = relativeLowerDeg;
        this.relativeUpperDeg = relativeUpperDeg;
        this.refRelativeRaanDeg = refRelativeRaanDeg;
        this.relativeRaanLowerDeg = relativeRaanLowerDeg;
        this.relativeRaanUpperDeg = relativeRaanUpperDeg;
    }
}
