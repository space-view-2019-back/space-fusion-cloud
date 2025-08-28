package com.wfms.dto.process;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class JoinProcessDTO {

    /**
     * 主键-int8雪花算法
     */
    @ApiModelProperty("节点ID")
    @NotNull
    private Long nodeId;

    @ApiModelProperty("关联流程信息")
    private ProcessInfoDataDTO processData;

}
