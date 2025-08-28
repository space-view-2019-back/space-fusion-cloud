package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReportConditionTypeEnum {

    /**
     * 卫星
     */
    SATELLITE(1),
    /**
     * 星座
     */
    CONSTELLATION(2);

    @JsonValue
    @EnumValue
    private Integer type;

    @JsonCreator
    public static ReportConditionTypeEnum getEnum(Integer type) {
        ReportConditionTypeEnum[] enums = ReportConditionTypeEnum.values();
        for (ReportConditionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
