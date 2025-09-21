package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamTask;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 我的题库，题库分页列表
 */
@Data
public class ExamDetailVo extends BExamTask {

    /**
     * 总题数
     */
    private Long totalQuestion;

    /**
     * 是否有正在进行的考试
     */
    private Boolean hasInProgressExam = false;

    /**
     * 考试中的记录id
     */
    private Long examIngRecordId;

    /**
     * 是否已经考过试
     */
    private Boolean hadExam = false;

    /**
     * 当前用户是否需要补考
     */
    private Boolean userNeedRepeatExam = false;

    /**
     * 当前用户已补考次数
     */
    private Long userRepeatExamCount;

    /**
     * 考试总分
     */
    private BigDecimal totalScore;

    /**
     * 及格分数
     */
    private BigDecimal passScore;

    /**
     * 是否存在考试进行中
     */
    private Boolean hadExamIng = false;

    /**
     * 是否通过
     */
    private Boolean whetherPass;

}
