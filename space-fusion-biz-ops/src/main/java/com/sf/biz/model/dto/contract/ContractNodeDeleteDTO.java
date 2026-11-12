package com.sf.biz.model.dto.contract;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 合同节点删除DTO
 */
@Schema(description = "合同节点删除DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeDeleteDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Schema(description = "节点ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;
}
