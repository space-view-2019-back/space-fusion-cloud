package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public enum AlgorithmTypeEnum {


    /**
     * 1 - 蓄电池趋势预测
     */
    BATTERY_VOLTAGE(1, "蓄电池趋势预测"),

    /**
     * 2 - 能量平衡判定
     */
    SATELLITE_ENERGY(2, "能量平衡判定"),

    /**
     * 3 - 能量平衡判定(平均法)
     */
    SATELLITE_ENERGY_AVERAGE(3, "能量平衡判定(平均法)"),

    /**
     * 4 - 太阳电池阵电流异常判定
     */
    SOLAR_ARRAY_CURRENT_FAULT(4, "太阳电池阵电流异常判定"),

    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AlgorithmTypeEnum getEnum(Integer type) {
        AlgorithmTypeEnum[] enums = AlgorithmTypeEnum.values();
        for (AlgorithmTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 把所有type值都放在一个list中，String Object List
     */
    public static List<Object> getTypeList() {
        return List.of(BATTERY_VOLTAGE.getType().toString(), SATELLITE_ENERGY.getType().toString(), SATELLITE_ENERGY_AVERAGE.getType().toString());
    }

    /**
     * 本算法的包id返回方法，返回-101L
     */
    public static long getPackageId() {
        return -101L;
    }

}
