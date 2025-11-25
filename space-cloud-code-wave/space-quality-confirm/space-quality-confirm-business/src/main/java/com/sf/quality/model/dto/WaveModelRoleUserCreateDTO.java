package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号角色绑定用户表创建请求DTO
 *
 * @author system
 * @since 2025-11-25
 */
@Data
@Accessors(chain = true)
public class WaveModelRoleUserCreateDTO {

    /**
     * 型号角色绑定ID，关联r_wave_model_role.id
     */
    @NotNull(message = "型号角色绑定ID不能为空")
    private Long modelRoleId;

    /**
     * 用户id
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;
}

