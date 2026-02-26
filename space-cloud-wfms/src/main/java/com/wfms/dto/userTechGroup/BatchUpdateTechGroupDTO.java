package com.wfms.dto.userTechGroup;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BatchUpdateTechGroupDTO {

    /**
     * 要修改的记录ID列表
     */
    @ApiModelProperty(value = "记录ID列表", required = true)
    @NotEmpty(message = "ID列表不能为空")
    private List<Long> ids;

    /**
     * 新的专业组
     */
    @ApiModelProperty(value = "专业组", required = true)
    @NotBlank(message = "专业组不能为空")
    private String techGroup;
}
