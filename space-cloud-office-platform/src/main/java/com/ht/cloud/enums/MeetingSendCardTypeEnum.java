package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 */
@Getter
@AllArgsConstructor
public enum MeetingSendCardTypeEnum {


    /**
     * 邀请
     */
    INVITE("INVITE", "邀请"),

    /**
     * 取消
     */
    CANCEL("CANCEL", "取消");


    @EnumValue
    @JsonValue
    private final String type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingSendCardTypeEnum getEnum(String type) {
        MeetingSendCardTypeEnum[] enums = MeetingSendCardTypeEnum.values();
        for (MeetingSendCardTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
