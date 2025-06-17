package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamAnalysisTotalVo {
    /**
     * 总正确率
     */
    private BigDecimal correctRate;
    /**
     * 总错误率
     */
    private BigDecimal errorRate;
    /**
     * 总人数
     */
    private Integer totalCount;
}
