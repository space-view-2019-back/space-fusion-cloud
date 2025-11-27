package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程保存请求DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessSaveDTO {

    /**
     * 业务ID
     */
    @NotNull(message = "业务ID不能为空")
    private Long busId;

    /**
     * 业务类型
     */
    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;

    /**
     * 流程名称
     */
    @NotEmpty(message = "流程名称不能为空")
    private String processName;

    /**
     * 钉钉流程JSON
     */
    @NotNull(message = "流程定义不能为空")
    private DingTalkProcessNodeDTO processJson;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 是否发布（true=发布，false=保存草稿）
     */
    private Boolean published = false;
} 