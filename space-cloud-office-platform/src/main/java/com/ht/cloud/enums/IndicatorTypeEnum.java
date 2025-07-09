package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum IndicatorTypeEnum {

    /**
     * 0 - 定量
     */
    QUANTITY(0),


    /**
     * 1 - 定性
     */
    QUALITATIVE(1),

    ;




    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static IndicatorTypeEnum getEnum(Integer type) {
        IndicatorTypeEnum[] enums = IndicatorTypeEnum.values();
        for (IndicatorTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
