package com.sf.schedule.model.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

/**
 * 动态表单分组删除DTO
 */
@Data
public class DynamicFormGroupDeleteDTO {
    
    /**
     * 分组ID
     */
    @NotNull(message = "分组ID不能为空")
    private Long id;
}
