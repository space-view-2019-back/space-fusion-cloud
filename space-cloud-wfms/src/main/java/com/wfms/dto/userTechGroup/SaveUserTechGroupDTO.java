package com.wfms.dto.userTechGroup;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveUserTechGroupDTO {

    /**
     * 主键ID（修改时必传）
     */
    @ApiModelProperty(value = "主键ID，修改时必传")
    private Long id;

    /**
     * 用户ID
     */
    @ApiModelProperty(value = "用户ID", required = true)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 专业组
     */
    @ApiModelProperty(value = "专业组", required = true)
    @NotBlank(message = "专业组不能为空")
    private String techGroup;
}
