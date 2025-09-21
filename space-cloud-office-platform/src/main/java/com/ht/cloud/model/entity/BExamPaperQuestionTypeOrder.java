package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 每张试卷的题型排序优先级表
 * </p>
 *
 * @author Wh
 * @since 2025-06-16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_paper_question_type_order")
public class BExamPaperQuestionTypeOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long paperId;

    private ExamQuestionTypeEnum type;

    /**
     * 该试卷下该题型的排序号，越小越靠前
     */
    private Integer sort;
}
