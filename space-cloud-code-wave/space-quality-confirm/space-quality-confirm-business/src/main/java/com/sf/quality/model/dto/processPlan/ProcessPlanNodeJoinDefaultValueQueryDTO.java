package com.sf.quality.model.dto.processPlan;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程策划节点关联默认值查询DTO
 *
 * @author system
 * @since 2025-01-09
 */
@Data
@Accessors(chain = true)
public class ProcessPlanNodeJoinDefaultValueQueryDTO {

    /**
     * 节点关联表单的表ID
     */
    @NotNull(message = "节点关联表单ID不能为空")
    private Long processPlanNodeJoinId;
}

