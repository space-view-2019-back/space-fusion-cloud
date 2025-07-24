package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamTaskAnalysisBaseVo {

    /**
     * 合格人数
     */
    private Long passedCount;

    /**
     * 未完成人数
     */
    private Long incompleteCount;

    /**
     * 合格率
     */
    private BigDecimal passRate;

    /**
     * 参加率
     */
    private BigDecimal joinRate;


}
