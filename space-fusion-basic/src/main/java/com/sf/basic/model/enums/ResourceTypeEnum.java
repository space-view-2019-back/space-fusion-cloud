package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResourceTypeEnum {

    /**
     * 菜单
     */
    MENU(0, "菜单"),

    /**
     * 目录
     */
    DIRECTORY(1, "目录"),

    /**
     * 外链
     */
    EXTERNAL_LINK(2, "外链"),

    /**
     * 按钮
     */
    BUTTON(3, "按钮");

    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;

    @JsonCreator
    public static ResourceTypeEnum getEntityByCode(Integer code) {
        for (ResourceTypeEnum ety : ResourceTypeEnum.values()) {
            if (ety.getValue().equals(code)) {
                return ety;
            }
        }
        return null;
    }
}
