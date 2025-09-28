package com.sf.form.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉审批方式枚举
 *
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum DingTalkActTypeEnum {

    /**
     * default - 依次审批（按顺序同意或拒绝）
     */
    DEFAULT("default", "依次审批"),

    /**
     * and - 会签
     */
    AND("and", "会签"),

    /**
     * or - 或签
     */
    OR("or", "或签");

    @EnumValue
    @JsonValue
    private final String type;   // 类型码

    private final String desc;   // 描述

    @JsonCreator
    public static DingTalkActTypeEnum getEnum(String type) {
        if (type == null) {
            return null;
        }
        DingTalkActTypeEnum[] enums = DingTalkActTypeEnum.values();
        for (DingTalkActTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 根据类型字符串获取枚举
     *
     * @param type 类型字符串
     * @return 枚举对象，如果不匹配返回null
     */
    public static DingTalkActTypeEnum fromType(String type) {
        return getEnum(type);
    }
}
