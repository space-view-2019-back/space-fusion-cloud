package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "合同节点拨款结果DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeFundsResultDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Schema(description = "节点ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;


    /**
     * 确认节点金额（含税）
     */
    @Schema(description = "确认节点金额（含税）")
    private BigDecimal taxValidNodeAmount;

    /**
     * 节点收/支时间
     */
    @Schema(description = "节点收/支时间")
    private LocalDate paymentDate;
}
