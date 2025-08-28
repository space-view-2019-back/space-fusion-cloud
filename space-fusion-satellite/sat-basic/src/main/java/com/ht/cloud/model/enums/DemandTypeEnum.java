package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DemandTypeEnum {

    EMERGENCY("emergency", "应急需求"),
    CYCLE("cycle", "周期需求"),
    SINGLE("single", "单次需求");

    private String code;
    private String msg;

    public static DemandTypeEnum getEnumByType(String type) {
        DemandTypeEnum[] enums = DemandTypeEnum.values();
        for (DemandTypeEnum temp : enums) {
            if (temp.getCode().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
