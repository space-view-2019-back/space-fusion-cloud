package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum DingCardTypeEnum {


    /**
     * 自定义ID卡片
     */
    CUSTOM_ID_CARD("CUSTOM_ID_CARD","自定义ID卡片"),


    /**
     * 流程卡片
     */
    PROCESS_CARD("PROCESS", "流程卡片"),


    /**
     * (普通)通知卡片
     */
    NOTIFY_CARD("NOTIFY_CARD", "通知卡片"),


    /**
     * 自定义带状态的卡片通知
     */
    STATUS_NOTIFY_CARD("STATUS_NOTIFY_CARD", "自定义带状态的卡片通知"),

    /**
     * 数字化看板
     */
    DIGITAL_BOARD("DIGITAL_BOARD", "数字化看板"),

    ;

    @JsonValue
    @EnumValue
    private String type;

    private String desc;

    @JsonCreator
    public static DingCardTypeEnum getEnumByType(String type) {
        DingCardTypeEnum[] enums = DingCardTypeEnum.values();
        for (DingCardTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }




}
