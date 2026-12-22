package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 合同节点逾期进展填报历史查询DTO
 * <p>字段集：合同节点ID。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Schema(description = "合同节点逾期进展填报历史查询DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeProgressQueryDTO {

    /**
     * 合同节点ID
     * <p>必填；待查询历史填报记录的合同节点唯一标识</p>
     */
    @NotNull(message = "合同节点ID不能为空")
    @Schema(description = "合同节点ID，必填；待查询历史填报记录的合同节点唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;

}
