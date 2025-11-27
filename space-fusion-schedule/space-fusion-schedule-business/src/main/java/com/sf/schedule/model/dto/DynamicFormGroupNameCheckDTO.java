package com.sf.schedule.model.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

/**
 * 动态表单分组名称检查DTO
 */
@Data
public class DynamicFormGroupNameCheckDTO {
    
    /**
     * 分组名称
     */
    @NotBlank(message = "分组名称不能为空")
    private String groupName;
    
    /**
     * 排除的分组ID（用于更新时检查）
     */
    private Long excludeId;
}
