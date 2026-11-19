package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预算导入模式
 * <p>决定同一项目同一年度重复导入时，旧数据怎么处理。</p>
 */
@Getter
@AllArgsConstructor
public enum BudgetImportModeEnum {

    /**
     * 整单覆盖：先清空该项目本年全部明细，再写入 Excel 数据
     */
    WHOLE(1, "整单覆盖"),

    /**
     * 仅覆盖出现的科目：Excel 中出现的科目覆盖，未出现的保留
     */
    MERGE(2, "仅覆盖出现科目"),

    ;

    @JsonValue
    @EnumValue
    private final Integer code;

    private final String label;

    @JsonCreator
    public static BudgetImportModeEnum fromValue(Integer code) {
        for (BudgetImportModeEnum mode : values()) {
            if (mode.getCode().equals(code)) {
                return mode;
            }
        }
        return WHOLE;
    }
}
