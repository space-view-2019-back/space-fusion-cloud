package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 性别枚举类
 */
@Getter
@AllArgsConstructor
public enum GenderEnum {

    /**
     * 未知性别
     */
    UNKNOWN(0, "未知"),

    /**
     * 男性
     */
    MALE(1, "男"),

    /**
     * 女性
     */
    FEMALE(2, "女");

    @JsonValue
    @EnumValue
    private Integer type;


    private String desc;

    @JsonCreator
    public static GenderEnum getEnumByType(Integer type) {
        GenderEnum[] enums = GenderEnum.values();
        for (GenderEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

}