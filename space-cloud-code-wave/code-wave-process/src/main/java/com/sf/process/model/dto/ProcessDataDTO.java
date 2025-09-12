package com.sf.process.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;

/**
 * 流程数据保存请求DTO（第二步保存流程定义）
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessDataDTO {

    /**
     * 流程配置ID
     */
    @NotNull(message = "流程配置ID不能为空")
    private Long configId;

    /**
     * 钉钉流程JSON
     */
    @NotNull(message = "流程定义不能为空")
    private DingTalkProcessNodeDTO processJson;
}
