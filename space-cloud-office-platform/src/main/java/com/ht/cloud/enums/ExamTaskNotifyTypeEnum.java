package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 试卷任务通知类型枚举
 */
@Getter
@AllArgsConstructor
public enum ExamTaskNotifyTypeEnum {
    /**
     * 开始前（考试任务开始前）
     */
    BEFORE_START(1, "开始前"),

    /**
     * 结束前(单次考试)
     */
    BEFORE_END(2, "结束前"),

    /**
     * 结束考试任务前
     */
    BEFORE_EXAM_TASK_END(3, "结束考试任务前"),

    /**
     * 考试中手动提醒
     */
    MANUAL_REMIND(4, "考试中手动提醒"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamTaskNotifyTypeEnum getEnum(Integer code) {
        ExamTaskNotifyTypeEnum[] enums = ExamTaskNotifyTypeEnum.values();
        for (ExamTaskNotifyTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
