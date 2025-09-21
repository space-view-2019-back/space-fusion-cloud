package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * <p>
 * 用户考试DTO
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class QueryExamTaskAnalysisDTO extends Page<Object> {

    /**
     * 考试任务名称
     */
    private String title;

    /**
     * 仅查看未删除的考试任务
     */
    private Boolean noDeleted;

    /**
     * 考试周期开始时间
     */
    private LocalDateTime startTime;

    /**
     * 考试周期结束时间
     */
    private LocalDateTime endTime;

    /**
     * 考试分类id
     */
    private Long categoryId;


}
