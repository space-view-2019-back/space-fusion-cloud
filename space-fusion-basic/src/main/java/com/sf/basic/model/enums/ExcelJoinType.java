package com.sf.basic.model.enums;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum ExcelJoinType {

    /**
     * 空类型，直接取值
     */
    EMPTY("EMPTY", StrUtil.EMPTY),

    /**
     * 横向用括号拼接
     */
    ROW_BRACKETS_JOIN("ROW_BRACKETS_JOIN", "%s(%s)"),
    /**
     * 纵向用换行拼接
     */
    COLUMN_CR_JOIN("COLUMN_CR_JOIN", StrUtil.CR),
    ;

    @JsonValue
    @EnumValue
    private String type;

    private String joinFmt;

}
