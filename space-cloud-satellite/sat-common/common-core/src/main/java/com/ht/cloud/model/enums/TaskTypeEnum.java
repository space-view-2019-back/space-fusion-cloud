package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum TaskTypeEnum {
    ANY(0, "任意"),
    TELEMETRY_PLAN(1, "测控"),
    DATA_TRANSMISSION_TASK(2, "数传"),
    IMAGING_TASK(3, "成像"),
    REMOTE_SENSING_TASK(4, "遥感载荷"),
    METEOROLOGICAL_TASK(5, "气象载荷");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static TaskTypeEnum getEnumByType(Integer type) {
        TaskTypeEnum[] enums = TaskTypeEnum.values();
        for (TaskTypeEnum temp : enums) {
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
