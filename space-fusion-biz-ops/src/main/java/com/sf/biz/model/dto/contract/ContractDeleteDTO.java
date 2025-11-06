package com.sf.biz.model.dto.contract;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.NotNull;

/**
 * 合同删除DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractDeleteDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;
}
