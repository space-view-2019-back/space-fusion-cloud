package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingStatusEnum {

    /**
     * 0 - 提交
     * 会议提交
     */
    SUBMIT(0, "提交"),

    /**
     * 1 - 流程中
     * 会议流程中
     */
    PROCESS(1, "流程中"),

    /**
     * 2 - 会议中
     * 会议中
     */
    MEETING(2, "会议中"),

    /**
     * 99 - 撤销
     * 会议撤销
     */
    CANCEL(99, "撤销");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingStatusEnum getEnum(Integer status) {
        MeetingStatusEnum[] enums = MeetingStatusEnum.values();
        for (MeetingStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
