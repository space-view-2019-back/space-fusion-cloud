package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamTask;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ExamTaskAnalysisByDeptVo {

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

    // ------------------

    /**
     * 部门id
     */
    private Long deptId;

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
