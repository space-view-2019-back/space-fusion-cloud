package com.sf.biz.model.dto.contract;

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
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeJoinDingDTO {

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点ID不能为空")
    private Long contractNodeID;

    /**
     * 钉钉流程实例列表
     */
    @NotEmpty(message = "钉钉流程实例列表")
    private  List<Long> dingProcessInstances;

    /**
     * 钉钉流程类型
     */
    @NotBlank(message = "钉钉流程类型")
    private  String  processType;

}
