package com.ht.cloud.model.vo.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 试卷表 (独立实体)
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamRecordUserAnswerVo {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 关联考试记录
     */
    private Long recordId;

    /**
     * 原题目ID
     */
    private Long originQuestionId;

    /**
     * 试卷题目ID
     */
    private Long paperQuestionId;

    /**
     * JSON格式存储用户答案
     */
    private String userAnswer;


    /**
     * 题目分值
     */
    private BigDecimal score;

    /**
     * 答题时间
     */
    private LocalDateTime answerTime;


    /**
     * 问题题目冗余
     */
    private String title;


    /**
     * 冗余存储题目类型
     */
    private ExamQuestionTypeEnum type;

    /**
     * 冗余存储题目选项
     */
    private String options;

    /**
     * 填空空格数量(统计)
     */
    private Integer fillBlankGridNum;
}
