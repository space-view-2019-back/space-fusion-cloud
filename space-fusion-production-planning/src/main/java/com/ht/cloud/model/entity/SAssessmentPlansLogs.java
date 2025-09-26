package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ht.cloud.model.enums.PlanStatusEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-09-08
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("s_assessment_plans_logs")
public class SAssessmentPlansLogs implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划ID
     */
    private Long planId;

    /**
     * 描述
     */
    private String planDesc;

    /**
     * 当前计划的状态
     */
    private PlanStatusEnum planStatus;

    /**
     * 计划时间
     */
    private LocalDate planDate;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    public SAssessmentPlansLogs(Long planId, String planDesc, PlanStatusEnum planStatus, LocalDate planDate, Long createdBy) {
        this.id = IdUtil.getSnowflakeNextId();
        this.planId = planId;
        this.planDesc = planDesc;
        this.planStatus = planStatus;
        this.planDate = planDate;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
    }
}
