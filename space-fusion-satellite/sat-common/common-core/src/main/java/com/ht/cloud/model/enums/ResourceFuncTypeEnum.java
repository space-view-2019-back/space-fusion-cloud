package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResourceFuncTypeEnum {

    /**
     * 常规菜单
     */
    NORMAL(0, "常规菜单"),

    /**
     * 遥测参数菜单
     */
    PARAM(1, "遥测参数菜单"),

    /**
     * 遥控指令菜单
     */
    INSTRUCTION(2, "遥控指令菜单"),

    /**
     * AIS菜单
     */
    AIS(3, "AIS菜单");;

    @JsonValue
    @EnumValue
    private Integer type;

    private String description;

    @JsonCreator
    public static ResourceFuncTypeEnum getEnum(Integer type) {
        ResourceFuncTypeEnum[] enums = ResourceFuncTypeEnum.values();
        for (ResourceFuncTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
