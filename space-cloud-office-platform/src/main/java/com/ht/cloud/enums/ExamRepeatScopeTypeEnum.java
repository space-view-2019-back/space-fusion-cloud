package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 补考范围类型
 */
@Getter
@AllArgsConstructor
public enum ExamRepeatScopeTypeEnum {
    /**
     * 仅不合格可补考
     */
    ONLY_UNQUALIFIED(1, "仅不合格可补考"),

    /**
     * 不合格及未参加均可补考
     */
    UNQUALIFIED_AND_NOT_PARTICIPATE(2, "不合格及未参加均可补考"),

    /**
     * 仅未参加可补考
     */
    ONLY_NOT_PARTICIPATE(3, "仅未参加可补考"),

    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static ExamRepeatScopeTypeEnum getEnum(Integer code) {
        ExamRepeatScopeTypeEnum[] enums = ExamRepeatScopeTypeEnum.values();
        for (ExamRepeatScopeTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
