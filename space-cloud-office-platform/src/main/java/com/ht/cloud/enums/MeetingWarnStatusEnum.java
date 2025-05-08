package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingWarnStatusEnum {


    /**
     * 0 - 待发送
     * 待发送
     */
    PENDING(0, "待发送"),

    /**
     * 1 - 发送中
     * 发送中
     */
    PROCESSING(1, "发送中"),

    /**
     * 2 - 已发送
     * 已发送
     */
    SENT(2, "已发送"),


    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingWarnStatusEnum getEnum(Integer status) {
        MeetingWarnStatusEnum[] enums = MeetingWarnStatusEnum.values();
        for (MeetingWarnStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
