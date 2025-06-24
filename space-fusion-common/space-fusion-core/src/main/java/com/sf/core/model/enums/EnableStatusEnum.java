package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EnableStatusEnum {

    ENABLE(1, "可用"),
    DISABLE(0, "不可用");

    @JsonValue
    @EnumValue
    private Integer code;


    private String msg;

    @JsonCreator
    public static EnableStatusEnum getEnumByType(Integer cdoe) {
        EnableStatusEnum[] enums = EnableStatusEnum.values();
        for (EnableStatusEnum temp : enums) {
            if (temp.getCode().equals(cdoe)) {
                return temp;
            }
        }
        return null;
    }
}
