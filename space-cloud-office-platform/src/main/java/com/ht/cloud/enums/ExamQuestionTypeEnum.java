package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 试题类型枚举
 */
@Getter
@AllArgsConstructor
public enum ExamQuestionTypeEnum {
    /**
     * 单选题
     */
    SINGLE_CHOICE(1, "单选题"),

    /**
     * 多选题
     */
    MULTIPLE_CHOICE(2, "多选题"),

    /**
     * 判断题
     */
    JUDGMENT(3, "判断题"),

    /**
     * 填空题
     */
    FILL_BLANK(4, "填空题"),
    
    /**
     * 问答题
     */
    ESSAY(5, "问答题");

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamQuestionTypeEnum getEnum(Integer code) {
        ExamQuestionTypeEnum[] enums = ExamQuestionTypeEnum.values();
        for (ExamQuestionTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
