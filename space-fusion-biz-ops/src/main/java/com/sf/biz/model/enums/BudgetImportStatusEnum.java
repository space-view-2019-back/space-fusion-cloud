package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预算导入批次状态
 */
@Getter
@AllArgsConstructor
public enum BudgetImportStatusEnum {

    /**
     * 成功：全部项目/科目都匹配上
     */
    SUCCESS(1, "成功"),

    /**
     * 部分成功：存在未匹配项目或未匹配科目，已导入匹配上的部分
     */
    PARTIAL(2, "部分成功"),

    /**
     * 失败：没有可导入的数据
     */
    FAILED(3, "失败"),

    ;

    @JsonValue
    @EnumValue
    private final Integer code;

    private final String label;

    @JsonCreator
    public static BudgetImportStatusEnum fromValue(Integer code) {
        for (BudgetImportStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return FAILED;
    }
}
