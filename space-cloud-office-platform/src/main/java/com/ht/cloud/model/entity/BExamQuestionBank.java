package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考试题库表
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_question_bank")
public class BExamQuestionBank implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 题库名称
     */
    private String name;

    /**
     * 题库分类id
     */
    private Long categoryId;

    private Long createUserId;

    private LocalDateTime createTime;

    private Long updateUserId;

    private LocalDateTime updateTime;

    /**
     * 难易程度
     */
    private ExamQuestionBankDifficultyLevelEnum difficultyLevel;

    /**
     * 状态 0禁用 1启用
     */
    private ExamQuestionBankStatusEnum status;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;
}
