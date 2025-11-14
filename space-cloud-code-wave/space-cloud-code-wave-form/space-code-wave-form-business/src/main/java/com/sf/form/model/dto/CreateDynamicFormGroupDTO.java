package com.sf.form.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;

/**
 * 创建动态表单分组DTO
 */
@Data
public class CreateDynamicFormGroupDTO {
    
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

    /**
     * 系统id
     */
    @NotNull(message = "系统id不能为空")
    private Long systemId;
}
