package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 我的题库，题库分页列表
 */
@Data
public class ExamTaskShowPageVo extends BExamTask {
    /**
     * 考试时长
     */
    private BigDecimal duration;

    /**
     * 满分分数
     */
    private BigDecimal totalScore;

    /**
     * 及格分数
     */
    private BigDecimal passScore;
}
