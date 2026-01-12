package com.sf.quality.model.dto.processPlan;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程策划节点关联默认值保存DTO
 *
 * @author system
 * @since 2025-01-09
 */
@Data
@Accessors(chain = true)
public class ProcessPlanNodeJoinDefaultValueSaveDTO {

    /**
     * 字段名称
     */
    @NotBlank(message = "字段名称不能为空")
    private String fieldName;

    /**
     * 默认值（根据控件类型可以是字符串、JSON等）
     */
    @NotBlank(message = "默认值不能为空")
    private String defaultValue;
}

