package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingUnionDebugTypeEnum {

    /**
     * 0 - 无需记录
     */
    NO_RECORD(0, "无需记录"),

    /**
     * 1 - 院信息中心对接联调
     */
    ACADEMY_INFO_CENTER_DOCKING_DEBUGGING(1, "院信息中心对接联调"),

    /**
     * 2 - 深研院对接联调
     */
    SHENZHEN_ACADEMY_DOCKING_DEBUGGING(2, "深研院对接联调");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingUnionDebugTypeEnum getEnum(Integer status) {
        MeetingUnionDebugTypeEnum[] enums = MeetingUnionDebugTypeEnum.values();
        for (MeetingUnionDebugTypeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 校验是否为联调，如果枚举是两个联调，则返回true
     */
    public static boolean isUnionDebug(MeetingUnionDebugTypeEnum meetingUnionDebugTypeEnum) {
        return meetingUnionDebugTypeEnum == ACADEMY_INFO_CENTER_DOCKING_DEBUGGING || meetingUnionDebugTypeEnum == SHENZHEN_ACADEMY_DOCKING_DEBUGGING;
    }

}
