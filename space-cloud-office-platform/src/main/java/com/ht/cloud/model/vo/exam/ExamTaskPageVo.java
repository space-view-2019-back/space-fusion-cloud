package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BExamTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的题库，题库分页列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamTaskPageVo extends BExamTask {
    /**
     * 已考试人员数量
     */
    private Long hadExamUserCount;

    /**
     * 总题数
     */
    private Long totalQuestion;
}
