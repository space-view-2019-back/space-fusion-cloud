package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 题库题目表
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_question")
public class BExamQuestion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联题库
     */
    private Long bankId;

    /**
     * 关联题目分类
     */
    private Long categoryId;

    /**
     * 问题标题
     */
    private String title;

    /**
     * 1-单选 2-多选 3-判断 4-填空
     */
    private ExamQuestionTypeEnum type;

    /**
     * JSON格式存储选项
     */
    private String options;

    /**
     * JSON格式存储答案
     */
    private String answer;

    /**
     * 答案解析
     */
    private String analysis;

    private Long createUserId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Long updateUserId;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;
}
