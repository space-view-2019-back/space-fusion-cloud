package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingRoomLockTypeEnum {

    /**
     * 0 - 指定会议室
     * 指定会议室
     */
    LOCK_APPOINT_ROOM(0, "指定会议室"),

    /**
     * 1 - 是当前登录人作为审批人的所有会议室
     * 是当前登录人作为审批人的所有会议室
     */
    LOCK_UNDER_NAME(1, "是当前登录人作为审批人的所有会议室");


    @EnumValue
    @JsonValue
    private final Integer type;   // 类型

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingRoomLockTypeEnum getEnum(Integer type) {
        MeetingRoomLockTypeEnum[] enums = MeetingRoomLockTypeEnum.values();
        for (MeetingRoomLockTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
