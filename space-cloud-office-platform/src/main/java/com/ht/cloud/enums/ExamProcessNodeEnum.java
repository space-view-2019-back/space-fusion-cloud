package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamProcessNodeEnum {

    /**
     * 自评
     */
    SELF_EVALUATION(0,"员工自评"),

    /**
     * 上级评价（行政）
     */
    SUPERVISOR_EVALUATION(1,"上级评价(行政)"),

    /**
     * 上级评价（业务）
     */
    BUS_SUPERVISOR_EVALUATION(2,"上级评价(业务)"),

    /**
     * 指定负责人
     */
    ASSESS_USER_ID(3,"指定考评人");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码
    private final String desc;   //描述

    private final String desc;   //描述


    @JsonCreator
    public static ExamProcessNodeEnum getEnum(Integer status) {
        ExamProcessNodeEnum[] enums = ExamProcessNodeEnum.values();
        for (ExamProcessNodeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
