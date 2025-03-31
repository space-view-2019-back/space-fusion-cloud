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
     * 0 - 编辑保存
     * 编辑保存
     */
    SUBMIT(0, "编辑保存"),


    /**
     * 0 - 正常
     * 正常
     */
    NORMAL(1, "正常"),

    /**
     * 50 - 已结束
     * 会议已结束
     */
    END(50, "已结束"),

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
