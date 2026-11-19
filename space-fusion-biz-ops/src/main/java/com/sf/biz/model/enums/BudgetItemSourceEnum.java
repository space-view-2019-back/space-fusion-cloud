package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预算明细来源
 */
@Getter
@AllArgsConstructor
public enum BudgetItemSourceEnum {

    /**
     * Excel 导入
     */
    IMPORT(1, "导入"),

    /**
     * 手工填报
     */
    MANUAL(2, "手工"),

    ;

    @JsonValue
    @EnumValue
    private final Integer code;

    private final String label;

    @JsonCreator
    public static BudgetItemSourceEnum fromValue(Integer code) {
        for (BudgetItemSourceEnum source : values()) {
            if (source.getCode().equals(code)) {
                return source;
            }
        }
        return MANUAL;
    }
}
