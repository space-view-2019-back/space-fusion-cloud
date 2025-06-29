package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 考核计划范围
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_kpi_examine_range")
public class BKpiExamineRange implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考核计划ID
     */
    private Long examPlanId;

    /**
     * 用户ID
     */
    private String assignInfo;

    /**
     * 指标模板ID
     */
    private Long indicatorTemplateId;

    /**
     * 序号
     */
    private Integer sort;

}
