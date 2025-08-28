package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WatchDataType {

    INSTRUCTION(1, "指令"),
    ERROR(2, "故障"),
    PARAM(3, "参数"),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static WatchDataType getEnum(Integer type) {
        WatchDataType[] enums = WatchDataType.values();
        for (WatchDataType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
