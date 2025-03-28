package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingWarnWayEnum {


    /**
     * 0 - 无提醒
     * 无提醒
     */
    NONE(0, "无提醒"),

    /**
     * 1 - 提前5分钟
     * 提前5分钟
     */
    BEFORE_FIVE_MIN(1, "提前5分钟"),

    /**
     * 2 - 提前15分钟
     * 提前15分钟
     */
    BEFORE_FIFTEEN_MIN(2, "提前15分钟"),

    /**
     * 3 - 提前30分钟
     * 提前30分钟
     */
    BEFORE_THIRTY_MIN(3, "提前30分钟"),

    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingWarnWayEnum getEnum(Integer status) {
        MeetingWarnWayEnum[] enums = MeetingWarnWayEnum.values();
        for (MeetingWarnWayEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
