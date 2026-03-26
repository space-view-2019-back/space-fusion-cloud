package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.enums.SyncTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum AlgorithmCalcTypeEnum {
    /**
     * 0 - 正常计算
     */
    NORMAL(0, "正常计算"),

    /**
     * 1 - 查询批量计算
     */
    QUERY_BATCH(1, "查询批量计算"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AlgorithmCalcTypeEnum getEnumByType(Integer type) {
        AlgorithmCalcTypeEnum[] enums = values();
        for (AlgorithmCalcTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }
}
