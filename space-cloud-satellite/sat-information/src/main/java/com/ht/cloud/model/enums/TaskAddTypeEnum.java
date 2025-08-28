package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum TaskAddTypeEnum {

    TELEMETRY_PLAN(1, "测控圈次", false),
    TELEMETRY_PLAN_TEST(3, "测控测试圈次", true),
    DATA_TRANSMISSION(2, "数传圈次", false),
    DATA_TRANSMISSION_TEST(4, "数传测试圈次", true),
    ;

    @JsonValue
    @EnumValue
    private final Integer type;

    private final String desc;

    private final Boolean isTest;

    @JsonCreator
    public static TaskAddTypeEnum getEnum(Integer type) {
        for (TaskAddTypeEnum ety : TaskAddTypeEnum.values()) {
            if (ety.getType().equals(type)) {
                return ety;
            }
        }
        return null;
    }
}
