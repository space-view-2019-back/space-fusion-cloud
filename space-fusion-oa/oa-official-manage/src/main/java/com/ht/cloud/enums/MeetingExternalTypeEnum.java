package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingExternalTypeEnum {

    /**
     * 0 - 否（内部）
     */
    INTERNAL(0, "否（内部）"),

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
    public static MeetingExternalTypeEnum getEnum(Integer status) {
        MeetingExternalTypeEnum[] enums = MeetingExternalTypeEnum.values();
        for (MeetingExternalTypeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
