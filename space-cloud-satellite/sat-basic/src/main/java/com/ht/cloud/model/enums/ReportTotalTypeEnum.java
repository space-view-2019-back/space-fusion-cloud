package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum ReportTotalTypeEnum {

    /**
     * 区间
     */
    RANG(1, 3, 1, Arrays.asList("MAX", "MIN", "AVG")),
    /**
     * 变化总计数
     */
    COUNT(2, 1, 1, Arrays.asList("TOTAL_COUNT")),

    /**
     * 状态
     */
    STATUS(3, 1, 1, Arrays.asList("STATUS_RATIO")),

    /**
     * 异常
     */
    EXCEPTION_PARAM(4, 1, 2, Arrays.asList("EXCEPTION_PARAM")),

    /**
     * 结论
     */
    RESULT(5, 1, 2, Arrays.asList("RESULT")),

    /**
     * 异常结论
     */
    EXCEPTION_RESULT(6, 1, 2, Arrays.asList("EXCEPTION_RESULT")),

    /**
     * 映射类型
     */
    PARAM_INFO(7, 1, 1, Arrays.asList("PARAM_INFO")),

    /**
     * 映射类型
     */
    OTHER(8, 1, 1, Arrays.asList("OTHER")),

    /**
     * 映射类型
     */
    DATA(9, 1, 1, Arrays.asList("OTHER"));

    @JsonValue
    @EnumValue
    private Integer type;

    private Integer rowSpan;

    private Integer colSpan;

    private List<String> valueList;

    @JsonCreator
    public static ReportTotalTypeEnum getEnum(Integer type) {
        ReportTotalTypeEnum[] enums = ReportTotalTypeEnum.values();
        for (ReportTotalTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
