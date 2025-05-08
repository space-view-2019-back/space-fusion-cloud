package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingCancelSourceEnum {



    MEETING(0, "会议列表取消"),


    PROCESS(1, "流程列表取消");


    @EnumValue
    @JsonValue
    private final Integer sourceId;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingCancelSourceEnum getEnum(Integer status) {
        MeetingCancelSourceEnum[] enums = MeetingCancelSourceEnum.values();
        for (MeetingCancelSourceEnum temp : enums) {
            if (temp.getSourceId().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
