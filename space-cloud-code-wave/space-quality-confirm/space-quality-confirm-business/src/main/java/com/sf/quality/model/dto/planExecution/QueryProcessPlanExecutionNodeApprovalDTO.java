package com.sf.quality.model.dto.planExecution;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 查询流程策划执行节点审批状态DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class QueryProcessPlanExecutionNodeApprovalDTO {

    /**
     * 流程策划执行实例ID
     */
    @NotNull(message = "流程策划执行实例ID不能为空")
    private Long processPlanExecutionId;
}

