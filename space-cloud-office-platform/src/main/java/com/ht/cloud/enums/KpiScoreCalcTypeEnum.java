package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiScoreCalcTypeEnum {

    /**
     * 0: Sum(指标分数)，默认方式，不显示权重设置
     */
    PURE_SUM(0),

    /**
     * 1: Sum(指标分数 * 指标权重)，显示指标权重设置
     */
    INDEX_WEIGHTED_SUM(1),

    /**
     *  2:  Sum(指标分数 * 指标所在分类权重)，显示分类权重设置
     */
    CATEGORY_WEIGHTED_SUM(2),

    /**
     * 3: Sum(指标分数 * 指标权重 * 指标所在分类权重)，显示分类权重设置
     */
    FULL_WEIGHTED_SUM(3);
    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static KpiScoreCalcTypeEnum getEnum(Integer type) {
        KpiScoreCalcTypeEnum[] enums = KpiScoreCalcTypeEnum.values();
        for (KpiScoreCalcTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
