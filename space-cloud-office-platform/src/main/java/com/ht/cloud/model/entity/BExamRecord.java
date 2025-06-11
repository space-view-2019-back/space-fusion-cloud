package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamRecordStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考试记录表
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_record")
public class BExamRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联考试ID
     */
    private Long examTaskId;

    /**
     * 关联试卷ID
     */
    private Long paperId;

    /**
     * 关联用户ID
     */
    private Long userId;

    /**
     * 开始答题时间
     */
    private LocalDateTime startTime;

    /**
     * 提交答题试卷时间
     */
    private LocalDateTime submitTime;

    /**
     * 实际用时(秒)
     */
    private Integer duration;

    /**
     * 得分
     */
    private BigDecimal score;

    /**
     * 答对题目数
     */
    private Integer correctCount;

    /**
     * 答错题目数
     */
    private Integer wrongCount;

    /**
     * 考试状态 0-进行中 1-已提交 2-自动提交 3-批改完成
     */
    private ExamRecordStatusEnum status;

    /**
     * 总题数
     */
    private Long totalQuestion;

    /**
     * 最迟提交时间
     */
    private LocalDateTime maxSubmitTime;
}
