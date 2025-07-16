package com.wfms.dto.work;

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
public class WorkTypeSwapDTO {

    @ApiModelProperty(value = "上层ID")
    private Long topId;

    @NotNull(message = "交换ID")
    @ApiModelProperty(value = "交换ID", required = true)
    private Long swapId;

}
