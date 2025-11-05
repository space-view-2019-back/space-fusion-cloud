package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 用户型号角色关联表创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveModelUserRoleCreateDTO {

    /**
     * 用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 型号ID，关联b_wave_model.id
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 角色ID，关联b_wave_role.id
     */
    @NotNull(message = "角色ID不能为空")
    private Long roleId;
}
