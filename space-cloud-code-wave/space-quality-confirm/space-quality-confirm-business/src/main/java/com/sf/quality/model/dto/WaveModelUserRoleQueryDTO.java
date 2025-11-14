package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelUserRole;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 用户型号角色关联表查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelUserRoleQueryDTO extends Page<RWaveModelUserRole> {

    /**
     * 用户ID
     */
    private Long userId;


    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 型号名称（模糊）
     */
    private String modelName;

    /**
     * 角色ID
     */
    private Long roleId;

    /**
     * 角色名称（模糊）
     */
    private String roleName;
}
