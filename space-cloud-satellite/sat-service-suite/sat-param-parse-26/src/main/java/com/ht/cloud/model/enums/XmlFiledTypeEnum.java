package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum XmlFiledTypeEnum {

    FILED(1, "字段"),

    ATTRIBUTE(2, "属性"),

    ONLY_VALUE(3, "只设置值"),

    EMPTY(4, "什么都不做");

    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;

    @JsonCreator
    public static XmlFiledTypeEnum getEnum(Integer code) {
        for (XmlFiledTypeEnum ety : XmlFiledTypeEnum.values()) {
            if (ety.getValue().equals(code)) {
                return ety;
            }
        }
        return null;
    }
}
