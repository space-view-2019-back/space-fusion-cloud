package com.sf.form.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 审批类型枚举
 * 用于标识流程节点的审批方式
 *
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum ApplyTypeEnum {

    /**
     * 0 - 会签（与签）
     * 所有审批人同意才通过
     */
    AND_APPLY(0, "与签"),

    /**
     * 1 - 或签
     * 其中一名审批人拒绝或拒绝即可
     */
    OR_APPLY(1, "或签"),

    /**
     * 2 - 抄送节点
     * 仅用于通知，不需要审批
     */
    NOTIFIER(2, "抄送节点"),

    /**
     * 3 - 依次审批
     * 按顺序依次审批（默认）
     */
    SEQUENTIAL_APPLY(3, "依次审批");

    @EnumValue
    @JsonValue
    private final Integer code;   // 类型码

    private final String desc;    // 描述

    @JsonCreator
    public static ApplyTypeEnum getEnum(Integer code) {
        if (code == null) {
            return null;
        }
        ApplyTypeEnum[] enums = ApplyTypeEnum.values();
        for (ApplyTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 根据代码获取枚举
     *
     * @param code 类型代码
     * @return 枚举对象，如果不匹配返回null
     */
    public static ApplyTypeEnum fromCode(Integer code) {
        return getEnum(code);
    }
}
