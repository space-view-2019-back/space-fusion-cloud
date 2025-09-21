package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiWeightTypeEnum {

    /**
     * 0: 指标分类
     */
    INDICATOR_CATEGORY(0),

    /**
     * 1: 详细指标
     */
    INDICATOR_DETAIL(1),

    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static KpiWeightTypeEnum getEnum(Integer type) {
        KpiWeightTypeEnum[] enums = KpiWeightTypeEnum.values();
        for (KpiWeightTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
