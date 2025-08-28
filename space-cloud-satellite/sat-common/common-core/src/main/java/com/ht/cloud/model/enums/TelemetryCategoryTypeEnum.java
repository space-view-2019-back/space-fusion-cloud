package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 遥测包/遥测参归类类型
 */
@Getter
@AllArgsConstructor
public enum TelemetryCategoryTypeEnum {
    TELEMETRY(1, "遥测"),
    DATA_TRANSMISSION(2, "数传"),
    CUSTOM(3, "自定义");

    @JsonValue
    @EnumValue
    private final int type;

    private final String desc;

    @JsonCreator
    public static TelemetryCategoryTypeEnum getEnumByType(int type) {
        return switch (type) {
            case 1 -> TELEMETRY;
            case 2 -> DATA_TRANSMISSION;
            case 3 -> CUSTOM;
            default -> null;
        };
    }
}
