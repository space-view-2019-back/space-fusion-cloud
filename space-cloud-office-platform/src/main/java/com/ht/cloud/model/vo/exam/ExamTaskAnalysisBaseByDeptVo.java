package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamTaskAnalysisBaseByDeptVo {

    /**
     * 可见范围
     */
    private Long visibleScopeCount;

    /**
     * 已参加考试人数
     */
    private Long hadJoinExamCount;

    /**
     * 不合格人数
     */
    private Long unPassedCount;

    /**
     * 最低分
     */
    private BigDecimal lowestScore;

    /**
     * 最高分
     */
    private BigDecimal highestScore;

    /**
     * 平均分
     */
    private BigDecimal averageScore;


}
