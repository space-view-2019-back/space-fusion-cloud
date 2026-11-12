package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 合同节点关联钉钉实例
 */
@Schema(description = "合同节点关联钉钉实例DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeJoinDingDTO {

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点ID不能为空")
    @Schema(description = "合同节点ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractNodeID;

    /**
     * 钉钉流程实例列表
     */
    @NotNull
    @Schema(description = "钉钉流程实例ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private  Long dingProcessInstanceId;

    /**
     * 钉钉流程类型
     */
    @NotBlank(message = "钉钉流程类型")
    @Schema(description = "钉钉流程类型，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private  String  processType;

}
