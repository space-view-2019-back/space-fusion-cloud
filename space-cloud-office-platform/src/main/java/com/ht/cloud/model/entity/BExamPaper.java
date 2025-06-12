package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamPaperMultipleQuestionTypeEnum;
import com.ht.cloud.enums.ExamPaperStatusEnum;
import com.ht.cloud.enums.ExamPaperTypeEnum;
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
    private ExamPaperTypeEnum type;

    /**
     * 多选题得分设置 0全部正确得分 1部分正确得分
     */
    private ExamPaperMultipleQuestionTypeEnum multipleQuestionType;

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
     *  删除标记
     */
    private Boolean deleteFlag;

    /**
     * 及格线
     */
    private BigDecimal passLine;

    /**
     * 状态
     */
    private ExamPaperStatusEnum status;

    /**
     * 选择的题库ids
     */
    private String pickBankIds;

    /**
     * 选择的题库配置
     */
    private String pickBankConfig;
}
