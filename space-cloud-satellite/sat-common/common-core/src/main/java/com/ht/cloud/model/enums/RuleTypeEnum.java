package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RuleTypeEnum {

    THRESHOLD(1, "阈值"),
    DESC_NORMAL(2, "状态正常"),
    DESC_ERROR(3, "状态异常"),
    NO_CHANGE_OVER_TIME(4, "随时间无变化"),
    DECREASE_WITH_TIME(5, "随时间递减"),
    INCREASE_WITH_TIME(6, "随时间递增"),
    COMBINE_CHECK(7, "联合计算"),
    MODULE_ADDITION(8, "模加"),
    RANGE_CHANGE(9, "范围变化");

    private Integer type;

    private String description;

    public static RuleTypeEnum getEnum(Integer type) {
        RuleTypeEnum[] enums = RuleTypeEnum.values();
        for (RuleTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
