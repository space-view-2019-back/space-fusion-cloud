package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 试卷类型枚举
 */
@Getter
@AllArgsConstructor
public enum ExamPaperMultipleQuestionTypeEnum {
    /**
     * 全部正确得分
     */
    ALL_CORRECT(1, "全部正确得分"),

    /**
     * 部分正确得分
     */
    PARTIAL_CORRECT(2, "部分正确得分"),

    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamPaperMultipleQuestionTypeEnum getEnum(Integer code) {
        ExamPaperMultipleQuestionTypeEnum[] enums = ExamPaperMultipleQuestionTypeEnum.values();
        for (ExamPaperMultipleQuestionTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
