package com.sf.schedule.model.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

/**
 * 动态表单分组详情查询DTO
 */
@Data
public class DynamicFormGroupDetailDTO {
    
    /**
     * 分组ID
     */
    @NotNull(message = "分组ID不能为空")
    private Long id;
}
