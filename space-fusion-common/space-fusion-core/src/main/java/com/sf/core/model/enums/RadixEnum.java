package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 进制类型
 */
@AllArgsConstructor
public enum RadixEnum {
    BIN(2, "二进制"),
    OCT(8, "八进制"),
    DEC(10, "十进制"),
    HEX(16, "十六进制");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static RadixEnum getEnumByType(Integer type) {
        RadixEnum[] enums = RadixEnum.values();
        for (RadixEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }
}
