package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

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
}
