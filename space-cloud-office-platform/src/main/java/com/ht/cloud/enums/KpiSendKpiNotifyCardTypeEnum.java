package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiSendKpiNotifyCardTypeEnum {

    /**
     * 0: 评估卡片
     */
    EVALUATE_CARD(0, "评估卡片"),

    /**
     * 1: 确认卡片
     */
    CONFIRM_CARD(1, "确认卡片"),

    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型

    /**
     * 描述
     */
    private final String desc;


    @JsonCreator
    public static KpiSendKpiNotifyCardTypeEnum getEnum(Integer type) {
        KpiSendKpiNotifyCardTypeEnum[] enums = KpiSendKpiNotifyCardTypeEnum.values();
        for (KpiSendKpiNotifyCardTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
