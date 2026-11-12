package com.sf.biz.model.dto.contract;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 合同详情查询DTO
 */
@Schema(description = "合同详情查询DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractDetailQueryDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    @Schema(description = "合同ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;
}
