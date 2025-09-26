package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 型号节点金额汇总VO
 *
 * @author Wh
 * @since 2025-09-18
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelNodeAmountSummaryVO {

    /**
     * 汇总ID
     */
    private Long summaryId;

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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;
}
