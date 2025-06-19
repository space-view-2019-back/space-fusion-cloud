package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamTask;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamTaskAnalysisPageVo extends BExamTask {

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
