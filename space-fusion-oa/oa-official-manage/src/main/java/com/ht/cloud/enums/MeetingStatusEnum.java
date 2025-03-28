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
     * 0 - 已提交流程
     * 已提交流程
     */
    PROCESS(0, "已提交流程"),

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
