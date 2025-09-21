package com.ht.cloud.model.vo.exam;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.enums.ExamPaperMultipleQuestionTypeEnum;
import com.ht.cloud.enums.ExamPaperStatusEnum;
import com.ht.cloud.enums.ExamPaperTypeEnum;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
public class ExamRecordPaperVo {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 试卷名称
     */
    private String name;

    /**
     * 满分分数
     */
    private BigDecimal totalScore;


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
     * 问题列表
     */
    List<ExamRecordUserAnswerVo> questionList;

    /**
     * 考试记录id
     */
    private Long examRecordId;

    /**
     * 用户当前考试开始时间
     */
    private LocalDateTime userExamStartTime;

}
