package com.ht.cloud.model.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RuleNoteTypeEnum {

    CONDITION("condition", "条件", 0),
    INSTRUCTION("instruction", "指令", 1),
    GROUP("group", "分组", 3),
    BRANCH("branch", "括号", 2);

    @JsonValue
    private String code;

    private String desc;

    private Integer type;

    public static RuleNoteTypeEnum getEnum(String code) {
        RuleNoteTypeEnum[] enums = RuleNoteTypeEnum.values();
        for (RuleNoteTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
