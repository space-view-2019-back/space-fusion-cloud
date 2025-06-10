package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 试卷任务类型枚举
 */
@Getter
@AllArgsConstructor
public enum ExamTaskTypeEnum {
    /**
     * 线上考试
     */
    ONLINE_EXAM(1, "线上考试"),


    /**
     * 线下考试
     */
    OFFLINE_EXAM(2, "线下考试"),


    /**
     * 练习模式
     */
    PRACTICE(3, "练习模式"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamTaskTypeEnum getEnum(Integer code) {
        ExamTaskTypeEnum[] enums = ExamTaskTypeEnum.values();
        for (ExamTaskTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
