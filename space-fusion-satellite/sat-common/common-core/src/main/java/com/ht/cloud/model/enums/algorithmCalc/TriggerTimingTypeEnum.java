package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TriggerTimingTypeEnum {


    /**
     * 出境后触发
     */
    AFTER_OUTGOING(1, "出境后触发"),

    /**
     * 定时触发
     */
    TIMING(2, "定时触发"),

    /**
     * TLE更新触发
     */
    TLE_UPDATE(3, "TLE更新触发"),

    /**
     * 定时触发（TLE版本）
     */
    TIMING_TLE(4, "定时触发（TLE版本）"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static TriggerTimingTypeEnum getEnum(Integer type) {
        TriggerTimingTypeEnum[] enums = TriggerTimingTypeEnum.values();
        for (TriggerTimingTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
