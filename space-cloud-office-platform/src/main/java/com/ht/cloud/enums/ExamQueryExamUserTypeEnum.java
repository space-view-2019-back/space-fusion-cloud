package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 查询类型
 */
@Getter
@AllArgsConstructor
public enum ExamQueryExamUserTypeEnum {
    /**
     * 所有考试人员
     */
    ALL(0, "所有考试人员"),

    /**
     * 可见范围
     */
    VISIBLE_SCOPE(1, "可见范围"),


    /**
     * 参加
     */
    PARTICIPATE(2, "参加"),


    /**
     * 合格
     */
    PASS(3, "合格"),

    /**
     * 不合格
     */
    FAIL(4, "不合格"),

    /**
     * 未完成
     */
    UNFINISHED(5, "未完成"),

    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamQueryExamUserTypeEnum getEnum(Integer code) {
        ExamQueryExamUserTypeEnum[] enums = ExamQueryExamUserTypeEnum.values();
        for (ExamQueryExamUserTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
