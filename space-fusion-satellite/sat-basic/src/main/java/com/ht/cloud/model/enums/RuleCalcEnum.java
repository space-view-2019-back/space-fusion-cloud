package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RuleCalcEnum {

    AND("and", "&&", " 并且 "),
    OR("or", "||", " 或者 ");

    private String code;

    private String calc;

    private String desc;

    public static RuleCalcEnum getEnum(String calc) {
        RuleCalcEnum[] enums = RuleCalcEnum.values();
        for (RuleCalcEnum temp : enums) {
            if (temp.getCalc().equals(calc)) {
                return temp;
            }
        }
        return null;
    }

    public static RuleCalcEnum getEnumByCode(String code) {
        RuleCalcEnum[] enums = RuleCalcEnum.values();
        for (RuleCalcEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
