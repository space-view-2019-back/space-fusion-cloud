package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程更新请求DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessUpdateDTO {

    /**
     * 流程配置ID
     */
    @NotNull(message = "流程配置ID不能为空")
    private Long id;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 流程名称
     */
    private String processName;

    /**
     * 钉钉流程JSON
     */
    private DingTalkProcessNodeDTO processJson;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 是否发布（true=发布，false=保存草稿）
     */
    private Boolean published;
} 