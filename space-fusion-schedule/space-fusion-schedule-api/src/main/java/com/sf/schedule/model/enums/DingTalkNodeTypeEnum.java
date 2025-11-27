package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉流程节点类型枚举
 *
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum DingTalkNodeTypeEnum {

    /**
     * start - 开始节点
     */
    START("start", "开始节点"),

    /**
     * approver - 审批节点
     */
    APPROVER("approver", "审批节点"),

    /**
     * route - 路由节点
     */
    ROUTE("route", "路由节点"),

    /**
     * condition - 条件节点
     */
    CONDITION("condition", "条件节点"),

    /**
     * notifier - 抄送节点
     */
    NOTIFIER("notifier", "抄送节点"),

    /**
     * audit - 办理节点
     */
    AUDIT("audit", "办理节点");

    @EnumValue
    @JsonValue
    private final String type;   // 类型码

    private final String desc;   // 描述

    @JsonCreator
    public static DingTalkNodeTypeEnum getEnum(String type) {
        if (type == null) {
            return null;
        }
        DingTalkNodeTypeEnum[] enums = DingTalkNodeTypeEnum.values();
        for (DingTalkNodeTypeEnum temp : enums) {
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
    public static DingTalkNodeTypeEnum fromType(String type) {
        return getEnum(type);
    }
} 