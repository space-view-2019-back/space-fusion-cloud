package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 型号金额汇总表
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_model_summary")
public class BModelSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 计划确认收入金额
     */
    private BigDecimal plannedRevenueAmount;

    /**
     * 已确认收入金额
     */
    private BigDecimal confirmedRevenueAmount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;
}
