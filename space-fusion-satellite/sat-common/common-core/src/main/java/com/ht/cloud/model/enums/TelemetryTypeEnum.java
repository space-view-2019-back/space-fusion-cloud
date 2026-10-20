package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 遥测类型
 */
@Getter
@AllArgsConstructor
public enum TelemetryTypeEnum {

    REALTIME((byte) 1, "测控实时"),
    DELAYED((byte) 2, "测控延时"),
    CAN_REALTIME((byte) 3, "CAN实时"),
    CAN_DELAYED((byte) 4, "CAN延时"),
    MIXED((byte) 5, "混合"),
    CAN_MIXED((byte) 6, "CAN混合"),
    DATA_TRANSMISSION((byte) 7, "数传除CAN外虚拟信道数据"),
    BDS_REALTIME((byte) 8, "北斗报文实时"),

    REALTIME_AOS((byte) 9, "测控实时_随路"),
    DELAYED_AOS((byte) 10, "测控延时_随路"),
    AOS_MIXED((byte) 11, "随路混合"),

    //"drop table if exists b_package_data_{0}_{1}

    ;

    @JsonValue
    @EnumValue
    private final byte type;

    private final String desc;

    @JsonCreator
    public static TelemetryTypeEnum getEnumByType(byte type) {
        return switch (type) {
            case 1 -> REALTIME;
            case 2 -> DELAYED;
            case 3 -> CAN_REALTIME;
            case 4 -> CAN_DELAYED;
            case 5 -> MIXED;
            case 6 -> CAN_MIXED;
            case 7 -> DATA_TRANSMISSION;
            case 8 -> BDS_REALTIME;
            case 9 -> REALTIME_AOS;
            case 10 -> DELAYED_AOS;
            case 11 -> AOS_MIXED;
            default -> null;
        };
    }

}
