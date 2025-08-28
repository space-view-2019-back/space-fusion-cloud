package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FunctionTypeEnum {

    TASK(1, "任务"),
    PLAN(2, "计划");

    private Integer code;
    private String msg;

    public static FunctionTypeEnum getEnumByType(Integer type) {
        FunctionTypeEnum[] enums = FunctionTypeEnum.values();
        for (FunctionTypeEnum temp : enums) {
            if (temp.getCode().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
