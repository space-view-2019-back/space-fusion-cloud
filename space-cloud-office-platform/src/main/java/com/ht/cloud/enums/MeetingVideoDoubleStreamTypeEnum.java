package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingVideoDoubleStreamTypeEnum {


    /**
     * 0 - 无双流
     * 无双流
     */
    NO_DOUBLE_STREAM(0, "无双流"),


    /**
     * 1 - 接收双流
     * 接收双流
     */
    RECEIVE_DOUBLE_STREAM(1, "接收双流"),

    /**
     * 2 - 发送双流
     * 接收双流
     */
    SEND_DOUBLE_STREAM(2, "发送双流"),

    /**
     * 3 - 收发双流
     * 收发双流
     */
    RECEIVE_SEND_DOUBLE_STREAM(3, "收发双流")
    ;


    @EnumValue
    @JsonValue
    private final Integer type;   // 类型码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingVideoDoubleStreamTypeEnum getEnum(Integer type) {
        MeetingVideoDoubleStreamTypeEnum[] enums = MeetingVideoDoubleStreamTypeEnum.values();
        for (MeetingVideoDoubleStreamTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
