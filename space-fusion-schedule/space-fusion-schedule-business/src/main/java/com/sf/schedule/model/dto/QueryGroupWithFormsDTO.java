package com.sf.schedule.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 查询分组及表单DTO
 * 根据系统ID查询分组和对应的表单列表
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class QueryGroupWithFormsDTO {

    /**
     * 系统ID
     */
    @NotNull(message = "系统ID不能为空")
    private Long systemId;
}

