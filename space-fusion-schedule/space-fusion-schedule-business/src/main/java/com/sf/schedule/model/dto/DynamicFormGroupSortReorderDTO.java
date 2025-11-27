package com.sf.schedule.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 动态表单分组名称检查DTO
 */
@Data
public class DynamicFormGroupSortReorderDTO {
    /**
     * 分组ID
     */
    @NotNull(message = "分组ID不能为空")
    Long groupId;

    /**
     * 排序号
     */
    @NotNull(message = "排序号不能为空")
    Integer sort;
}
