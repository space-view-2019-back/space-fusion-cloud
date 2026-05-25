package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReportParamTypeEnum {

    //区间类，适用于电压、电流、温度等有上下限范围的数值型参数
    RANGE(1),
    //计数类，适用于次数、计数、数量、累计值等参数
    COUNT(2),
    //状态类，适用于通/断、开/关、主份/备份等离散状态参数
    STATUS(3),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    @JsonCreator
    public static ReportParamTypeEnum getEnum(Integer type) {
        ReportParamTypeEnum[] enums = ReportParamTypeEnum.values();
        for (ReportParamTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}