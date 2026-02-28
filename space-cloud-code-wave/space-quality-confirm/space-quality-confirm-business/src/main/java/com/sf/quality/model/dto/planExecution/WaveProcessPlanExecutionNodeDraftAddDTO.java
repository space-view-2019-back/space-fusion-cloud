package com.sf.quality.model.dto.planExecution;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class WaveProcessPlanExecutionNodeDraftAddDTO {

    /**
     * 流程策划执行节点ID
     */
    @NotNull(message = "流程策划执行节点ID不能为空")
    private Long processPlanExecutionNodeId;


    /**
     * 草稿数据
     */
    @NotEmpty(message = "草稿数据不能为空")
    private String draftData;

    /**
     * 用户ID(前端不传)
     */
    private Long userId;
}
