package com.wfms.dto.techGroup;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveTechGroupDTO {

    /**
     * 主键ID（修改时必传）
     */
    @ApiModelProperty(value = "主键ID，修改时必传")
    private Long id;

    /**
     * 专业组名称
     */
    @ApiModelProperty(value = "专业组名称", required = true)
    @NotBlank(message = "专业组名称不能为空")
    private String techGroup;
}
