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
 * <p>
 * 付款实绩口径统一由「节点付款单」承载：本接口仅做校验与触发重算，
 * 节点的确认金额与收/支时间取自该节点下<b>已确认</b>付款单的合计与最近付款日期，
 * 故下方金额与日期字段仅为兼容前端保留，不再作为写入来源。
 * </p>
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
    @Schema(description = "确认节点金额（含税）；当前由已确认付款单合计决定，此字段仅兼容保留")
    private BigDecimal taxValidNodeAmount;

    /**
     * 节点收/支时间
     */
    @Schema(description = "节点收/支时间；当前由已确认付款单的最近付款日期决定，此字段仅兼容保留")
    private LocalDate paymentDate;
}
