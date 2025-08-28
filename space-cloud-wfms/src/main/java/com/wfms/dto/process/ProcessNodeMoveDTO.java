package com.wfms.dto.process;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessNodeMoveDTO {


    @NotNull
    @ApiModelProperty("流程ID")
    private Long processId;

    @NotNull
    @ApiModelProperty("节点ID")
    private Long nodeId;


    @ApiModelProperty("前置-节点ID")
    private Long preNodeId;

    @ApiModelProperty("分组节点ID")
    private Long groupNodeId;

}
