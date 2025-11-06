package com.sf.biz.model.dto.contract;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同节点拨款结果DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeFundsResultDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;


    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax;

    /**
     * 节点收/支时间
     */
    private LocalDate paymentDate;
}
