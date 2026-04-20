package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AlgorithmResultTypeEnum {


    /**
     * 0 - 根据algorithm_result_desc翻译
     */
    TRANSLATION(0, "根据algorithm_result_desc翻译"),

    /**
     * 1 - 原值
     */
    ORIGINAL_VALUE(1, "原值"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AlgorithmResultTypeEnum getEnum(Integer type) {
        AlgorithmResultTypeEnum[] enums = AlgorithmResultTypeEnum.values();
        for (AlgorithmResultTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
