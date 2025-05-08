package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UrgencyTypeEnum {


    /**
     * 0 - 平急
     * 表示紧急程度为平急，优先级最低，适用于普通的紧急情况。
     */
    NORMAL(0, "平急", "#4a90e2"),

    /**
     * 1 - 加急
     * 表示紧急程度为加急，优先级较高，适用于需要较高优先级处理的紧急情况。
     */
    URGENT(1, "加急", "#f5a623"),

    /**
     * 2 - 特急
     * 表示紧急程度为特急，优先级最高，适用于极其紧急、必须优先处理的情况。
     */
    EMERGENCY(2, "特急", "#d0021b");

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型

    private String desc;   // 描述

    private String color;   // 卡片颜色

    @JsonCreator
    public static UrgencyTypeEnum getEnum(Integer type) {
        UrgencyTypeEnum[] enums = UrgencyTypeEnum.values();
        for (UrgencyTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
