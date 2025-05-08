package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingStatusShowEnum {


    /**
     * 0 - 未发起
     * 未发起
     */
    SUBMIT(0, "未发起"),

    /**
     * 1 - 审批中
     * 审批中
     */
    PROCESSING(1, "审批中"),

    /**
     * 30 - 已拒绝
     * 会议流程已拒绝
     */
    REJECT(30, "在流程拒绝"),

    /**
     * 99 - 已取消
     * 已取消
     */
    CANCEL(99, "已取消"),


    /**
     * 201 - 已预约  审批完成且未超过会议开始时间
     */
    RESERVED(201, "已预约"),

    /**
     * 202 - 进行中  审批完成且在会议起始时间范围内
     */
    ING(202, "进行中"),

    /**
     * 203 - 已完结  审批完成且超过会议结束时间
     */
    END(203, "已完结"),
    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述



    @JsonCreator
    public static MeetingStatusShowEnum getEnum(Integer status) {
        MeetingStatusShowEnum[] enums = MeetingStatusShowEnum.values();
        for (MeetingStatusShowEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }



}
