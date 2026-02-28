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
public class WaveProcessPlanExecutionBackToWaitingDTO {

    /**
     * 表单ID
     */
    @NotNull(message = "表单ID不能为空")
    private Long formId;

    /**
     * 主表数据ID
     */
    @NotNull(message = "主表数据ID不能为空")
    private Long mainDataId;

    /**
     * 用户ID(前端不传)
     */
    private Long userId;
}

