package com.sf.basic.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EnableStatusEnum {

    ENABLE(1, "可用"),
    DISABLE(0, "不可用");

    private Integer code;
    private String msg;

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
