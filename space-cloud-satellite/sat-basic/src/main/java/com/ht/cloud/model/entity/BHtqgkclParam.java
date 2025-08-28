package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-06-21
 */
@Getter
@Setter
@TableName("b_htqgkcl_param")
public class BHtqgkclParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 圈次
     */
    private Integer qc;

    /**
     * 日期
     */
    private String rq;

    /**
     * 时间
     */
    private String sj;

    /**
     * 工作时间
     */
    private BigDecimal t;

    /**
     * 速度增量
     */
    private BigDecimal v;

    /**
     * 燃料消耗
     */
    private BigDecimal rh;

    /**
     * 半长轴
     */
    private BigDecimal axis;

    /**
     * 偏心率
     */
    private BigDecimal eccentricity;

    /**
     * 倾角
     */
    private BigDecimal inclination;

    /**
     * 升交点赤经
     */
    private BigDecimal raan;

    /**
     * 近地点幅角
     */
    private BigDecimal argOfPer;

    /**
     * 平近点角
     */
    private BigDecimal meanAn;

    /**
     * 数据时间
     */
    private LocalDateTime dataTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 导入人
     */
    private String importUser;
    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 来源文件
     */
    private String sourceFile;

    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String sateName;
}
