package com.sf.quality.model.dto.processPlan;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程策划定义更新请求DTO
 */
@Data
@Accessors(chain = true)
public class ProcessPlanDefinitionUpdateDTO {

    /**
     * 流程策划定义ID
     */
    @NotNull(message = "流程策划定义ID不能为空")
    private Long id;

    /**
     * 型号ID
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 流程策划名称
     */
    private String name;

    /**
     * 流程策划描述
     */
    private String description;
}


