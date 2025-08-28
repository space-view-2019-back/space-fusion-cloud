package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum ParamTypeEnum {

    /**
     * 数值类
     */
    NUMERIC(1, "数值类"),

    /**
     * 状态类（二元状态）
     */
    STATUS_BINARY(2, "状态类（二元状态）"),

    /**
     * 状态类（多元状态）
     */
    STATUS_MULTI(3, "状态类（多元状态）"),

    /**
     * 状态类（健康状态）
     */
    STATUS_HEALTH(4, "状态类（健康状态）"),

    /**
     * 状态类（无描述状态）
     */
    STATUS_NO_DESC(5, "状态类（无描述状态）"),

    /**
     * 内存类
     */
    MEMORY(6, "内存类"),

    /**
     * 时间类
     */
    TIME(7, "时间类"),

    /**
     * 计数类（常规计数）
     */
    COUNTER_NORMAL(8, "计数类（常规计数）"),

    /**
     * 计数类（错误计数）
     */
    COUNTER_ERROR(9, "计数类（错误计数）"),

    /**
     * 系统类
     */
    SYSTEM(10, "系统类"),

    /**
     * 无用类
     */
    USELESS(11, "无用类");

    @JsonValue
    @EnumValue
    private final Integer value;

    private final String description;

    @JsonCreator
    public static ParamTypeEnum getEnumByType(Integer value) {
        ParamTypeEnum[] enums = ParamTypeEnum.values();
        for (ParamTypeEnum temp : enums) {
            if (temp.getValue().equals(value)) {
                return temp;
            }
        }
        return null;
    }

    public static ParamTypeEnum getEnumByType(String description) {
        ParamTypeEnum[] enums = ParamTypeEnum.values();
        for (ParamTypeEnum temp : enums) {
            if (temp.getDescription().equals(description)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }
}
