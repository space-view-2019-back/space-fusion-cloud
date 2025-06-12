package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考核计划范围
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_kpi_examine_range")
public class BKpiExamineRange implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    private Long id;

    /**
     * 考核计划ID
     */
    private Long examPlanId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 指标模板ID
     */
    private Long indicatorTemplateId;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
