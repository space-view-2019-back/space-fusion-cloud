package com.sf.quality.model.dto.planExecution;

import com.sf.form.model.dto.DynamicDataInsertDTO;
import jakarta.validation.Valid;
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
public class WaveStartPlanNodeFormExecuteDTO {

    /**
     * 流程策划执行节点id
     */
    @NotNull(message = "流程策划执行节点id不能为空")
    private Long processPlanExecutionNodeId;

    @Valid
    @NotNull(message = "流程策划执行节点数据不能为空")
    private DynamicDataInsertDTO dynamicDataInsertDTO;

    /**
     * 登录用户id
     */
    private Long loginId;


}
