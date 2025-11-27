package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉审批类型枚举
 *
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum DingTalkApprovalTypeEnum {

    /**
     * MANUAL - 人工审批
     */
    MANUAL("MANUAL", "人工审批"),

    /**
     * AUTO_AGREE - 自动通过
     */
    AUTO_AGREE("AUTO_AGREE", "自动通过"),

    /**
     * AUTO_REFUSE - 自动拒绝
     */
    AUTO_REFUSE("AUTO_REFUSE", "自动拒绝");

    @EnumValue
    @JsonValue
    private final String type;   // 类型码

    private final String desc;   // 描述

    @JsonCreator
    public static DingTalkApprovalTypeEnum getEnum(String type) {
        if (type == null) {
            return null;
        }
        DingTalkApprovalTypeEnum[] enums = DingTalkApprovalTypeEnum.values();
        for (DingTalkApprovalTypeEnum temp : enums) {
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
    public static DingTalkApprovalTypeEnum fromType(String type) {
        return getEnum(type);
    }
}
