package com.sf.quality.model.dto.processPlan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划版本更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessPlanVersionUpdateDTO {

    /**
     * 版本ID
     */
    @NotNull(message = "版本ID不能为空")
    private Long versionId;

    /**
     * 流程策划节点列表
     */
    @Valid
    @NotEmpty(message = "流程策划节点不能为空")
    private List<ProcessPlanNodeSaveDTO> processPlanNodeList;
}
