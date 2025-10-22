package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 平台标识Enum（暂时用于低代码菜单）
 */
@Getter
@AllArgsConstructor
public enum SystemIdentityTypeEnum {

    /**
     * 低代码平台
     */
    LOW_CODE(1, "低代码平台");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static SystemIdentityTypeEnum getEnumByType(Integer type) {
        SystemIdentityTypeEnum[] enums = SystemIdentityTypeEnum.values();
        for (SystemIdentityTypeEnum temp : enums) {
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
