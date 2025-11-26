package com.sf.biz.model.dto.contract;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.NotNull;

/**
 * 合同节点j接收发票DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeReceiveInvoiceDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;

    /**
     * 是否接收发票
     */
    boolean receiveInvoice;
}
