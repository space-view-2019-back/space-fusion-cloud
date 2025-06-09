package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 试卷表 (独立实体)
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_paper")
public class BExamPaper implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 试卷名称
     */
    private String name;

    /**
     * 满分分数
     */
    private BigDecimal totalScore;

    private Long createUserId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 试卷类型
     */
    private Integer type;

    /**
     * 多选题得分设置 0全部正确得分 1部分正确得分
     */
    private Integer multipleQuestionType;

    /**
     * 及格分数
     */
    private BigDecimal passScore;

    /**
     * 总题数
     */
    private Long totalQuestion;

    /**
     * 考试时长（秒）
     */
    private Long duration;

    private Long updateUserId;

    /**
     * 试卷分类id
     */
    private Long categoryId;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;
}
