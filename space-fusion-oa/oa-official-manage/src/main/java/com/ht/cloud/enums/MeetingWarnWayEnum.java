package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingWarnWayEnum {


/*    *//**
     * 0 - 无提醒
     * 无提醒
     *//*
    NONE(0, "无提醒", 0L),*/


    /**
     * 1 - 提前15分钟
     * 提前15分钟
     */
    BEFORE_FIFTEEN_MIN(1, "提前15分钟", -15L,"您参加的会议大约还有15分钟左右开始，记得准时参加"),


    /**
     * 2 - 提前30分钟
     * 提前30分钟
     */
    BEFORE_THIRTY_MIN(2, "提前30分钟", -30L,"您参加的会议大约还有30分钟左右开始，记得准时参加"),


    /**
     * 3 - 提前1小时
     * 提前1小时
     */
    BEFORE_ONE_HOUR(3, "提前1小时", -60L,"您参加的会议大约还有1小时左右开始，记得准时参加"),

    /**
     * 4 - 提前2小时
     * 提前2小时
     */
    BEFORE_TWO_HOUR(4, "提前2小时", -120L,"您参加的会议大约还有2小时左右开始，记得准时参加"),

    /**
     * 5 - 提前1天
     * 提前1天
     */
    BEFORE_ONE_DAY(5, "提前1天", -1440L, "您参加的会议大约还有1天左右开始，记得准时参加"),


    /**
     * 6 - 提前2天
     * 提前2天
     */
    BEFORE_TWO_DAY(6, "提前2天", -2880L, "您参加的会议大约还有2天左右开始，记得准时参加"),

    ;


    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述

    // 多少分钟
    private final Long value;

    // 消息时间部分内容
    private String msgContent;


    @JsonCreator
    public static MeetingWarnWayEnum getEnum(Integer type) {
        MeetingWarnWayEnum[] enums = MeetingWarnWayEnum.values();
        for (MeetingWarnWayEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
