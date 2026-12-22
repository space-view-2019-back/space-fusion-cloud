package com.sf.biz.model.dto.contract;

import com.sf.biz.model.dto.BaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 待确认节点付款单查询DTO
 *
 * @since 2026-12-21
 */
@Schema(description = "待确认节点付款单查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePaymentPendingQueryDTO extends BaseDTO {

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点不能为空")
    @Schema(description = "合同节点ID（r_contracts_subject_nodes.id），必填",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractNodeId;
}
