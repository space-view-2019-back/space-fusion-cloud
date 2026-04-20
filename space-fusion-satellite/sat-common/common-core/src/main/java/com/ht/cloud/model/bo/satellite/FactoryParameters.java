package com.ht.cloud.model.bo.satellite;

import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * 卫星出厂参数，用于存储卫星各项出厂参数。
 */
@Data
public class FactoryParameters {

    /**
     * 卫星净重
     */
    private double satelliteWeight = 0.00;

    /**
     * 燃料质量
     */
    private double fuelMass = 0.00;

    /**
     * 迎风面积
     */
    private double windwardArea = 0.00;

    /**
     * 气阻系数
     */
    private double dragCoefficient = 0.00;

    /**
     * 光压面积
     */
    private double solarPressureArea = 0.00;

    /**
     * 光压系数
     */
    private double solarPressureCoefficient = 0.00;


    /**
     * 剩余燃料临界量
     */
    private double minFuelMass = 0.00;

    /**
     * 任务描述
     */
    private String taskDescription = StrUtil.EMPTY;

    public double getSatelliteTotalWeight() {
        return satelliteWeight+fuelMass;
    }
}
