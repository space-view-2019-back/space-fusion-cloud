package com.wfms.dto.process;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryByNodeProcessInfoDTO {

    @ApiModelProperty(value = "节点ID")
    @NotNull(message = "节点ID")
    private Long dataId;

}
