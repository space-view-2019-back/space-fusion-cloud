package com.sf.quality.model.dto.planExecution;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 执行流程版本请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveProcessPlanExecuteDTO {
    /**
     * 流程策划版本id
     */
    @NotNull(message = "流程策划版本id不能为空")
    private Long processPlanVersionId;

    /**
     * 执行标题
     */
    @NotBlank(message = "执行标题不能为空")
    private String executionTitle;

    /**
     * 备注
     */
    private String remark;

    private Long loginId;
}
