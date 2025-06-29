package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiUserKpiDetailStatusEnum {

    /**
     * 0: 初始化
     */
    INIT(0),


    /**
     * 1: 草稿
     */
    DRAFT(1),


    /**
     * 2: 已评估
     */
    EVALUATED(2),

    /**
     * 3: 撤回
     */
    WITHDRAWN(3),

    ;

    @EnumValue
    @JsonValue
    private final Integer status;   // 模板类型


    @JsonCreator
    public static KpiUserKpiDetailStatusEnum getEnum(Integer status) {
        KpiUserKpiDetailStatusEnum[] enums = KpiUserKpiDetailStatusEnum.values();
        for (KpiUserKpiDetailStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
