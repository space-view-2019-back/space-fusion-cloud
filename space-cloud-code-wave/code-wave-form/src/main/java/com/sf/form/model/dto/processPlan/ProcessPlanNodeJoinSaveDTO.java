package com.sf.form.model.dto.processPlan;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程策划节点保存DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessPlanNodeJoinSaveDTO {

    /**
     * 目标流程id
     */
    @NotNull(message = "目标流程id不能为空")
    private Long targetProcessId;

} 