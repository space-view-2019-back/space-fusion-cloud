package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamAnalysisOptionVo {
    /**
     * 选项
     */
    private String option;
    /**
     * 百分比
     */
    private BigDecimal percentage;
    /**
     * 选择人数
     */
    private Integer count;
}
