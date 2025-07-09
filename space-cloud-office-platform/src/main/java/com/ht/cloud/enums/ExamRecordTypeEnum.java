package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamRecordTypeEnum {


    /**
     * 1 - 第一次考试
     */
    FIRST_EXAM(1, "第一次考试"),


    /**
     * 2 - 补考
     */
    REPEAT_EXAM(2, "补考"),


    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ExamRecordTypeEnum getEnum(Integer status) {
        ExamRecordTypeEnum[] enums = ExamRecordTypeEnum.values();
        for (ExamRecordTypeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
