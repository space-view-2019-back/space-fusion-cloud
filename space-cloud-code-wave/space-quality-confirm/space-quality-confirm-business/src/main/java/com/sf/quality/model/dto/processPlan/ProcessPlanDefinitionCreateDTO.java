package com.sf.quality.model.dto.processPlan;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程策划定义创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessPlanDefinitionCreateDTO {

    /**
     * 型号ID
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 流程策划名称
     */
    @NotEmpty(message = "流程策划名称不能为空")
    private String name;

    /**
     * 流程策划描述
     */
    private String description;
}
