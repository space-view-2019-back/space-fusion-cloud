package com.sf.biz.model.dto.contract;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 合同节点j接收发票DTO
 */
@Schema(description = "合同节点接收发票DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeReceiveInvoiceDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Schema(description = "节点ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;

    /**
     * 是否接收发票
     */
    @Schema(description = "是否已收到足额发票")
    boolean receiveInvoice;
}
