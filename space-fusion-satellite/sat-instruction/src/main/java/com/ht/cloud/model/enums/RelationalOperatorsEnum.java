package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RelationalOperatorsEnum {

    EQ(" == ", "==", "【等于】"),
    NE(" != ", "!=", "【不等于】"),
    GT(" > ", ">", "【大于】"),
    LT(" < ", "<", "【小于】"),
    GE(" >= ", ">=", "【大于等于】"),
    LE(" <= ", "<=", "【小于等于】"),
    AND(" && ", "&&", "【并且】"),
    OR(" || ", "\\|\\|", "【或者】");

    private String expression;

    private String replaceExp;

    private String desc;

    public static RelationalOperatorsEnum getEnum(String expression) {
        RelationalOperatorsEnum[] enums = RelationalOperatorsEnum.values();
        for (RelationalOperatorsEnum temp : enums) {
            if (temp.getExpression().trim().equals(expression)) {
                return temp;
            }
        }
        return null;
    }


}
