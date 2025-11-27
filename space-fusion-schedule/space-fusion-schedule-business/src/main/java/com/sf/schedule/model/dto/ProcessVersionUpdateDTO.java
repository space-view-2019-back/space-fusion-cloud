package com.sf.schedule.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程版本更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessVersionUpdateDTO {

    /**
     * 版本ID
     */
    @NotNull(message = "版本ID不能为空")
    private Long versionId;

    /**
     * 钉钉流程JSON
     */
    @Valid
    @NotNull(message = "流程定义不能为空")
    private DingTalkProcessNodeDTO processJson;
}
