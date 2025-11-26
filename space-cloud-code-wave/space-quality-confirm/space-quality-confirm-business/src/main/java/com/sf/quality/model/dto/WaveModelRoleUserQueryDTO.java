package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelRoleUser;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号角色绑定用户表查询请求DTO
 *
 * @author system
 * @since 2025-11-25
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelRoleUserQueryDTO extends Page<RWaveModelRoleUser> {

    /**
     * 型号角色绑定ID
     */
    private Long modelRoleId;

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

