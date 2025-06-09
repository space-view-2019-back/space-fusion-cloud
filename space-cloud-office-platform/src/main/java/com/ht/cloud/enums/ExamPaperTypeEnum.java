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
public enum ExamPaperTypeEnum {
    /**
     * 固定
     */
    FIXED(1, "固定"),

    /**
     * 随机
     */
    RANDOM(2, "随机"),

    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamPaperTypeEnum getEnum(Integer code) {
        ExamPaperTypeEnum[] enums = ExamPaperTypeEnum.values();
        for (ExamPaperTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
