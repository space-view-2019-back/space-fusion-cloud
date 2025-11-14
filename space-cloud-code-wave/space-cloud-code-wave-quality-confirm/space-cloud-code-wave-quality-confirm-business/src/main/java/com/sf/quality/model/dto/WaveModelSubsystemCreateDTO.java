package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号分系统关联表创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveModelSubsystemCreateDTO {

    /**
     * 型号ID，关联b_wave_model.id
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 分系统ID，关联b_wave_subsystem.id
     */
    @NotNull(message = "分系统ID不能为空")
    private Long subsystemId;
}
