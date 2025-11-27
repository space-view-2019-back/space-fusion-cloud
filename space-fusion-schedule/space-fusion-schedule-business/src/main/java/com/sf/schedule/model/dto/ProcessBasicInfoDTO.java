package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程基本信息保存请求DTO（第一步保存）
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessBasicInfoDTO {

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
     * 流程描述
     */
    private String description;
}
