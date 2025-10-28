package com.sf.form.model.dto.processPlan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划版本创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessPlanVersionCreateDTO {

    /**
     * 流程策划定义ID
     */
    @NotNull(message = "流程策划定义ID不能为空")
    private Long processPlanDefinitionId;

    /**
     * 流程策划节点列表
     */
    @Valid
    @NotNull(message = "流程策划节点不能为空")
    private List<ProcessPlanNodeSaveDTO> processPlanNodeList;

    /**
     * 是否直接发布（true=发布，false=保存草稿）
     */
    private Boolean published = false;
}
