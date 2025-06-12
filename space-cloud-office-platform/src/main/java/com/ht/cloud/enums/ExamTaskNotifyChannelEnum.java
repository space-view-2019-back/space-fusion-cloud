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
public enum ExamTaskNotifyChannelEnum {
    /**
     * 钉钉通知
     */
    DING_DING(1, "钉钉通知"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamTaskNotifyChannelEnum getEnum(Integer code) {
        ExamTaskNotifyChannelEnum[] enums = ExamTaskNotifyChannelEnum.values();
        for (ExamTaskNotifyChannelEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
