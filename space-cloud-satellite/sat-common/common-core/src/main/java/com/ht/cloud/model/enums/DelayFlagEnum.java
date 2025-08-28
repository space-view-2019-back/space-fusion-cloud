package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum DelayFlagEnum {
    ALL(1, "不区分"),
    REALTIME(2, "实时"),
    DELAYED(3, "延时");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static DelayFlagEnum getEnumByType(Integer type) {
        DelayFlagEnum[] enums = DelayFlagEnum.values();
        for (DelayFlagEnum temp : enums) {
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

    public Boolean isDelayed() {
        if (this == ALL) {
            return null;
        }
        return this == DELAYED;
    }

    public static DelayFlagEnum getEnum(Boolean delayed) {
        if (delayed) {
            return DELAYED;
        } else {
            return REALTIME;
        }
    }

    public static DelayFlagEnum getDelayFlagEnum(TelemetryTypeEnum telemetryTypeEnum) {
        switch (telemetryTypeEnum) {
            case REALTIME:
            case CAN_REALTIME:
            case DATA_TRANSMISSION:
                return REALTIME;
            case DELAYED:
            case CAN_DELAYED:
                return DELAYED;
            default:
                return null;
        }
    }
}
