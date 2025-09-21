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
     * 满分分数
     */
    private BigDecimal totalScore;


    /**
     * 是否已考试
     */
    private Boolean hadExam;

    /**
     * 最后一次考试分数
     */
    private BigDecimal lastExamScore;

    /**
     * 最高分
     */
    private BigDecimal maxScore;

    /**
     * 考试次数
     */
    private Long examCount;

    /**
     * 当前用户是否需要补考
     */
    private Boolean userNeedRepeatExam = false;

    /**
     * 当前用户已补考次数
     */
    private Long userRepeatExamCount;

    /**
     * 总题数
     */
    private Long totalQuestion;

    /**
     * 是否存在考试进行中
     */
    private Boolean hasInProgressExam = false;

    /**
     * 是否通过
     */
    private Boolean whetherPass;
}
