package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;

import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 卫星相对参数表
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
@Data
@TableName("b_satellite_formation_param")
public class BSatelliteFormationParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 目标卫星ID
     */
    private Long satelliteId;

    /**
     * 参考卫星ID
     */
   @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Long refSatelliteId;

    /**
     * 参数值
     */
    private BigDecimal value;

    /**
     * 配置项（JSON）
     */
    private String valueJson;

    /**
     * 类型：0-相对相位，1-相对升交点赤经
     */
    private SatelliteFormationParamTypeEnum type;

    /**
     * Json数据
     */
    @TableField(exist = false)
    private Object jsonData;

    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String satelliteName;

    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String refSatelliteName="微厘200";

    public Long batchId(boolean basic) {
        return basic ?satelliteId : refSatelliteId;
    }
}
