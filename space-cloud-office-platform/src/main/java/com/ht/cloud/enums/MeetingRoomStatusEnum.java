package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingRoomStatusEnum {

    /**
     * 0 - 禁用
     * 会议室未启用
     */
    FORBIDDEN(0, "禁用"),

    /**
     * 1 - 启用
     * 会议室启用，状态正常。
     */
    ON(1, "启用");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingRoomStatusEnum getEnum(Integer status) {
        MeetingRoomStatusEnum[] enums = MeetingRoomStatusEnum.values();
        for (MeetingRoomStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
