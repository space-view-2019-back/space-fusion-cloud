package com.sf.form.model.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 更新动态表单分组DTO
 */
@Data
public class UpdateDynamicFormGroupDTO {
    
    /**
     * 分组ID
     */
    @NotNull(message = "分组ID不能为空")
    private Long id;
    
    /**
     * 分组名称
     */
    @NotBlank(message = "分组名称不能为空")
    private String groupName;
    
    /**
     * 分组描述
     */
    private String description;
    
    /**
     * 排序号
     */
    private Integer sortOrder;
}
