package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamRepeatScopeTypeEnum;
import com.ht.cloud.enums.ExamTaskStatusEnum;
import com.ht.cloud.enums.ExamTaskTypeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考试任务表
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_task")
public class BExamTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试标题
     */
    private String title;

    /**
     * 关联试卷
     */
    private Long paperId;

    /**
     * 考试时长(分钟)
     */
    private Long duration;

    /**
     * 考试周期开始时间
     */
    private LocalDateTime startTime;

    /**
     * 考试周期结束时间
     */
    private LocalDateTime endTime;

    private Long createUserId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 0-未发布 1-已发布 2-已结束
     */
    private ExamTaskStatusEnum status;

    private Long updateUserId;

    /**
     * 参加考试人员id json数组
     */
    private String joinUserIds;

    /**
     * 提前提醒分钟
     */
    private Long beforeNotifyMinute;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;

    /**
     * 是否需要补考
     */
    private Boolean needRepeatExam;

    /**
     * 补考范围
     */
    private ExamRepeatScopeTypeEnum repeatExamScopeType;

    /**
     * 最多补考次数
     */
    private Long maxRepeatExamCount;

    /**
     * 考试类型
     */
    private ExamTaskTypeEnum type;

    /**
     * 考试分类id
     */
    private Long categoryId;

    /**
     * 考试任务发布人id
     */
    private Long publishUserId;

    /**
     * 补考结束时间
     */
    private LocalDateTime repeatExamEndTime;
}
