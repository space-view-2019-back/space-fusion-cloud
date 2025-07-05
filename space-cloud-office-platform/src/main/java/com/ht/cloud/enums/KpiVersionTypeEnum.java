package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiVersionTypeEnum {

    /**
     * 0: 正常
     */
    NORMAL(0),


    /**
     * 1: 复制
     */
    COPY(1),


    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static KpiVersionTypeEnum getEnum(Integer type) {
        KpiVersionTypeEnum[] enums = KpiVersionTypeEnum.values();
        for (KpiVersionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
