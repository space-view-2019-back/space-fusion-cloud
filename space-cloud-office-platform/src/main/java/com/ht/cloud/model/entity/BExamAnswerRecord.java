package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 答题记录表
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_answer_record")
public class BExamAnswerRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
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
     * 是否正确
     */
    private Boolean isCorrect;

    /**
     * 题目分值
     */
    private BigDecimal score;

    /**
     * 答题时间
     */
    private LocalDateTime answerTime;

    /**
     * 正确答案
     */
    private String correctAnswer;

    /**
     * 问题题目冗余
     */
    private String title;

    /**
     * 答案解析
     */
    private String analysis;

    /**
     * 冗余存储题目类型
     */
    private ExamQuestionTypeEnum type;

    /**
     * 冗余存储题目选项
     */
    private String options;

    /**
     * 用户得分
     */
    private BigDecimal userScore;

    /**
     * 排序字段，同类型题目下的顺序（冗余paper question sort）
     */
    private Integer sort;

    /**
     * 关联用户id
     */
    private Long userId;
}
