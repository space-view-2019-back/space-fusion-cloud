package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamQuestionBankStatusEnum {

    /**
     * 0 - 禁用
     */
    FORBIDDEN(0, "禁用"),

    /**
     * 1 - 启用
     */
    ON(1, "启用");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ExamQuestionBankStatusEnum getEnum(Integer status) {
        ExamQuestionBankStatusEnum[] enums = ExamQuestionBankStatusEnum.values();
        for (ExamQuestionBankStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
