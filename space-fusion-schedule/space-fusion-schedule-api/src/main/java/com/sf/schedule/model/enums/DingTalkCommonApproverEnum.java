package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉常用审批人枚举
 *
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum DingTalkCommonApproverEnum {

    /**
     * specifiedMember - 指定成员
     */
    SPECIFIED_MEMBER("specifiedMember", "指定成员"),

    /**
     * self - 自己
     */
    SELF("self", "自己"),

    /**
     * role - 角色
     */
    ROLE("role", "角色");

    @EnumValue
    @JsonValue
    private final String type;   // 类型码

    private final String desc;   // 描述

    @JsonCreator
    public static DingTalkCommonApproverEnum getEnum(String type) {
        if (type == null) {
            return null;
        }
        DingTalkCommonApproverEnum[] enums = DingTalkCommonApproverEnum.values();
        for (DingTalkCommonApproverEnum temp : enums) {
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
    public static DingTalkCommonApproverEnum fromType(String type) {
        return getEnum(type);
    }
}
