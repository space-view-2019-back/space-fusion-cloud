package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 合同收藏/取消收藏DTO
 */
@Schema(description = "合同收藏/取消收藏DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractFavoriteDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    @Schema(description = "合同ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;
}
