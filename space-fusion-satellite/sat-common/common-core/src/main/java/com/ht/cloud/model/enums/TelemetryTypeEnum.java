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
    BDS_REALTIME((byte) 8, "北斗报文实时"),;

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
            default -> null;
        };
    }

    /**
     * 根据延迟标志和CAN标志获取遥测数据包类型。
     *
     * @param delayFlag 延迟标志，指示是否为延迟数据包
     * @param canFlag   CAN标志，指示是否为CAN数据包
     * @return 对应的遥测数据包类型
     */
    public static TelemetryTypeEnum getPackageType(Boolean delayFlag, Boolean canFlag) {
        if (delayFlag) {
            if (canFlag) {
                return CAN_DELAYED;
            } else {
                return DELAYED;
            }
        } else {
            if (canFlag) {
                return CAN_REALTIME;
            } else {
                return REALTIME;
            }
        }
    }

    /**
     * 根据延迟标志和CAN标志获取遥测数据包类型。
     *
     * @param delayFlagEnum 延迟标志枚举
     * @param canFlag       CAN标志，指示是否为CAN数据包
     * @return 对应的遥测数据包类型
     */
    public static TelemetryTypeEnum getPackageType(DelayFlagEnum delayFlagEnum, Boolean canFlag) {
        switch (delayFlagEnum) {
            case REALTIME -> {
                if (canFlag) {
                    return CAN_REALTIME;
                } else {
                    return REALTIME;
                }
            }
            case DELAYED -> {
                if (canFlag) {
                    return CAN_DELAYED;
                } else {
                    return DELAYED;
                }
            }
        }
        return null;
    }
}
