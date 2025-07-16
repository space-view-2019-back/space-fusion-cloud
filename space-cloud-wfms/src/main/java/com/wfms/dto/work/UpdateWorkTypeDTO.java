package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UpdateWorkTypeDTO {

    @ApiModelProperty(value = "ID（传值为修改）")
    @NotNull(message = "ID")
    private Long id;

    @ApiModelProperty(value = "名称(2-20)")
    @NotBlank(message = "名称")
    @Size(min = 2, max = 20)
    private String name;

}
