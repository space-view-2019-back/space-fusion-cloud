package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

// 前端根据id跳转枚举
@Getter
@AllArgsConstructor
public enum KpiSendKpiNotifyCardTypeFrontRedirectIdEnum {

    /**
     * -1: 复核列表
     */
    REVIEW_LIST(-1L, "复核列表"),

    /**
     * -2: 自评列表
     */
    SELF_EVALUATION_LIST(-2L, "自评列表"),
    ;

    @EnumValue
    @JsonValue
    private final Long type;   // 模板类型

    /**
     * 描述
     */
    private final String desc;


    @JsonCreator
    public static KpiSendKpiNotifyCardTypeFrontRedirectIdEnum getEnum(Long type) {
        KpiSendKpiNotifyCardTypeFrontRedirectIdEnum[] enums = KpiSendKpiNotifyCardTypeFrontRedirectIdEnum.values();
        for (KpiSendKpiNotifyCardTypeFrontRedirectIdEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
