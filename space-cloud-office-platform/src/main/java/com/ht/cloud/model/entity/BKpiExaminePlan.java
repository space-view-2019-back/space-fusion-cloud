package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 考核计划表
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_kpi_examine_plan")
public class BKpiExaminePlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划名称
     */
    private String name;

    /**
     * 考核期，例如：2024年第2季度
     */
    private String period;

    /**
     * 考核起始日期
     */
    private LocalDate examStartDate;

    /**
     * 考核结束日期
     */
    private LocalDate examEndDate;

    /**
     * 计划负责人，用户ids
     */
    private String ownerIds;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 记录创建人
     */
    private Long createdBy;

    /**
     * 记录更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 记录更新人
     */
    private Long updatedBy;

    /**
     * 评估开始时间
     */
    private LocalDate commentStartDate;

    /**
     * 评估结束时间
     */
    private LocalDate commentEndDate;

    /**
     * 发布时间
     */
    private LocalDateTime pushTime;

    /**
     * 发布状态(0 未发布，1 已发布)
     */
    private KpiExaminePlanStatusEnum pushStatus;

    /**
     * 系统备注
     */
    private String systemRemark;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;


    public BKpiExaminePlan(Long id, String name, String period, LocalDate examStartDate, LocalDate examEndDate, String ownerIds) {
        this.id = id;
        this.name = name;
        this.period = period;
        this.examStartDate = examStartDate;
        this.examEndDate = examEndDate;
        this.ownerIds = ownerIds;
    }
}
