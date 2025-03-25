package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LayoutTypeEnum {

    /**
     * 常规布局
     */
    NORMAL_LAYOUT(0, "常规布局"),

    /**
     * 外链
     */
    EXT_LINK(1, "外链"),

    /**
     * 定制布局
     */
    CUSTOM_LAYOUT(2, "定制布局");


    @JsonValue
    @EnumValue
    private Integer type;

    private String description;

    @JsonCreator
    public static LayoutTypeEnum getEnum(Integer type) {
        LayoutTypeEnum[] enums = LayoutTypeEnum.values();
        for (LayoutTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
