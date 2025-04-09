package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingRoomLimitTimeTypeEnum {

    /**
     * 2 - 不限制
     * 不限制
     */
    NO_LIMIT(0, "不限制"),

    /**
     * 1 - 近一周
     * 近一周
     */
    THIS_WEEK(1, "近一周"),

    /**
     * 2 - 近两周
     * 近两周
     */
    NEAR_TWO_WEEK(2, "近两周");


    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingRoomLimitTimeTypeEnum getEnum(Integer type) {
        MeetingRoomLimitTimeTypeEnum[] enums = MeetingRoomLimitTimeTypeEnum.values();
        for (MeetingRoomLimitTimeTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
