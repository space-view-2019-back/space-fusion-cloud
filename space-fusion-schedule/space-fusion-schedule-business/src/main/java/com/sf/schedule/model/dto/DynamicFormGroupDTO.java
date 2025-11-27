package com.sf.schedule.model.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 动态表单分组DTO
 * 用于接收前端传递的分组数据
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class DynamicFormGroupDTO {

    /**
     * 主键ID（更新时必填）
     */
    private Long id;

    /**
     * 分组名称
     */
    @NotBlank(message = "分组名称不能为空")
    private String groupName;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 更新人
     */
    private Long updateBy;
}
