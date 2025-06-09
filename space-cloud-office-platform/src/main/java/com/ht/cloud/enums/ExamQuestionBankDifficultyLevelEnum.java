package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamQuestionBankDifficultyLevelEnum {

    /**
     * 0 - 简单
     */
    SIMPLE(0, "简单"),

    /**
     * 1 - 一般
     */
    COMMONLY_EASY(1, "一般"),

    /**
     * 2 - 较难
     */
    COMMONLY_HARD(2, "较难"),

    /**
     * 3 - 困难
     */
    HARD(3, "困难");

    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ExamQuestionBankDifficultyLevelEnum getEnum(Integer status) {
        ExamQuestionBankDifficultyLevelEnum[] enums = ExamQuestionBankDifficultyLevelEnum.values();
        for (ExamQuestionBankDifficultyLevelEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
