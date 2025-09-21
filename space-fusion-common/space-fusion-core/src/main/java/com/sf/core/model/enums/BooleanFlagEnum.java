package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Boolean 类型枚举值
 */
@Getter
@AllArgsConstructor
public enum BooleanFlagEnum {


    /**
     * false
     */
    FALSE(0 ),

    /**
     * true
     */
    TRUE(1 );

    @JsonValue
    @EnumValue
    private Integer type;


    @JsonCreator
    public static BooleanFlagEnum getEnumByType(Integer type) {
        BooleanFlagEnum[] enums = BooleanFlagEnum.values();
        for (BooleanFlagEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
