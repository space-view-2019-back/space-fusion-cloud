package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 基准卫星记录表
 * </p>
 *
 * @author Wh
 * @since 2026-03-31
 */
@Data
@TableName("b_alnes_basic_satellite_record")
public class BAlnesBasicSatelliteRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 基准卫星ID
     */
    private Long basicSatelliteId;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 目标时间
     */
    private LocalDateTime targetAt;

    /**
     * 平根轨道ID
     */
    private Long meanOrbitId;

    /**
     * 轨道参数信息
     */
    private String refOrbitParam;

    /**
     * 是否自动计算
     */
    private boolean autoCalc;
}
