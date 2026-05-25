package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingUserGroupViewTypeEnum {

    /**
     * 1 - 个人（仅创建者可见）
     */
    PRIVATE(1, "个人"),

    /**
     * 2 - 所有人（公开可见）
     */
    PUBLIC(2, "所有人"),

    ;

    @EnumValue
    @JsonValue
    private final Integer type;

    private final String desc;

    @JsonCreator
    public static MeetingUserGroupViewTypeEnum getEnum(Integer type) {
        MeetingUserGroupViewTypeEnum[] enums = MeetingUserGroupViewTypeEnum.values();
        for (MeetingUserGroupViewTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}