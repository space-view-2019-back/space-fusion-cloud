package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号分系统列表查询请求DTO
 *
 * @author system
 * @since 2025-01-28
 */
@Data
@Accessors(chain = true)
public class WaveModelSubsystemListQueryDTO {

    /**
     * 型号ID（必传）
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;
}
