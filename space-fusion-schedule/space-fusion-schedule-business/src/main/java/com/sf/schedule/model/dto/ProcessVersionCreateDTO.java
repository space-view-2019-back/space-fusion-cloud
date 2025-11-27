package com.sf.schedule.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程版本创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessVersionCreateDTO {

    /**
     * 流程定义ID
     */
    @NotNull(message = "流程定义ID不能为空")
    private Long processDefinitionId;

    /**
     * 钉钉流程JSON
     */
    @Valid
    @NotNull(message = "流程定义不能为空")
    private DingTalkProcessNodeDTO processJson;

    /**
     * 是否直接发布（true=发布，false=保存草稿）
     */
    private Boolean published = false;

}
