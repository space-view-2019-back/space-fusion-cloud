package com.wfms.dto.process;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessCalcTimeDTO {


    @NotNull(message = "节点ID")
    private Long nodeId;

    @NotNull(message = "分钟")
    @Min(0)
    private Integer calcHour;

}
