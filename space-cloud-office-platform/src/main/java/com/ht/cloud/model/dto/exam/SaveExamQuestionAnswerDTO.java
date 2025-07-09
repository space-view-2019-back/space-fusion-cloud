package com.ht.cloud.model.dto.exam;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * 添加考试题库
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class SaveExamQuestionAnswerDTO {

    /**
     * 单选题答案
     */
    private ExamAnswerSingleChoiceDTO singleChoiceAnswer;

    /**
     * 多选题答案
     */
    private ExamAnswerMultipleChoiceDTO multipleChoiceAnswer;

    /**
     * 判断题答案
     */
    private ExamAnswerJudgmentDTO judgmentAnswer;

    /**
     * 填空题答案
     */
    private ExamAnswerFillBlankDTO fillBlankAnswer;


    /**
     * 简答题答案
     */
    private ExamAnswerEssayDTO essayAnswer;

}
