package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-10-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BTemperature implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 电阻类型，1-上拉电阻 2-下拉电阻
     */
    private Integer resistanceType;

    /**
     * 参数代号
     */
    private String paramCode;

    /**
     * 基准电压
     */
    private String referenceVoltage;

    /**
     * 固定电阻阻值
     */
    private Double fixedResistance;

    /**
     * 热敏型号
     */
    private Long thermistorId;

    /**
     * 热敏电阻计算公式y=kx+b中的k
     */
    private String thermistorValueK;

    /**
     * 热敏电阻计算公式y=kx+b中的b
     */
    private String thermistorValueB;

    /**
     * 固定值a
     */
    private Double valueA;

    /**
     * 固定值b
     */
    private Double valueB;

    /**
     * 固定值c
     */
    private Double valueC;

    /**
     * 卫星id
     */
    private Long satelliteId;


}
