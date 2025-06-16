package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 试卷题目表 (冗余存储题目信息)
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_paper_question")
public class BExamPaperQuestion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 试卷id
     */
    private Long paperId;

    /**
     * 原题目ID
     */
    private Long originQuestionId;

    /**
     * 题目来源题库ID
     */
    private Long bankId;

    /**
     * 冗余存储题目标题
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
     * 冗余存储题目答案
     */
    private String answer;

    /**
     * 题目分值
     */
    private BigDecimal score;

    /**
     * 冗余存储题目解析
     */
    private String analysis;

    /**
     * 排序字段，同类型题目下的顺序
     */
    private Integer sort;
}
