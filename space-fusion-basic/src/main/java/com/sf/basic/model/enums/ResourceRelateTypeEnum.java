package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResourceRelateTypeEnum {

    /**
     * 未关联
     */
    UN_RELATE(0, "未关联"),

    /**
     * 卫星
     */
    SATELLITE(1, "卫星"),

    /**
     * 分系统
     */
    SUB_SYSTEM(2, "分系统");

    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;

    @JsonCreator
    public static ResourceRelateTypeEnum getEntityByCode(Integer code) {
        for (ResourceRelateTypeEnum ety : ResourceRelateTypeEnum.values()) {
            if (ety.getValue().equals(code)) {
                return ety;
            }
        }
        return null;
    }
}
