package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingNotifyWayEnum {


    /**
     * 0 - 钉钉通知
     * 钉钉通知
     */
    DINGDING(0, "钉钉通知"),


    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingNotifyWayEnum getEnum(Integer status) {
        MeetingNotifyWayEnum[] enums = MeetingNotifyWayEnum.values();
        for (MeetingNotifyWayEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
