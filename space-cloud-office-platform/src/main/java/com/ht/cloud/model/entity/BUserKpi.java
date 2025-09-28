package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户绩效考核
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_user_kpi")
public class BUserKpi implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * KPI计划ID
     */
    private Long kpiPlanId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 评分
     */
    private Integer score;

    /**
     * 级别
     */
    private String level;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 是否手动调整过评级
     */
    private Boolean whetherManualAdjusted;

    /**
     * 原始级别
     */
    private String originalLevel;
}
