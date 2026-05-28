package com.ht.cloud.model.dto.orbit;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "切换升交点赤经配置启用状态请求参数")
@Data
public class ToggleRaanEnableDTO {

    @Schema(description = "配置ID", required = true)
    @NotNull(message = "配置ID不能为空")
    private Long id;

    @Schema(description = "启用标志：true-启用，false-禁用", required = true)
    @NotNull(message = "启用标志不能为空")
    private Boolean enableFlag;
}
