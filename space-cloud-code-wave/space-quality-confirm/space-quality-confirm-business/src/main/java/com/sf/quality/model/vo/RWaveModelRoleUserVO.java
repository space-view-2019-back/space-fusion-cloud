package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelRoleUser;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号角色绑定用户表VO
 *
 * @author Wh
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RWaveModelRoleUserVO extends RWaveModelRoleUser {

    /**
     * 型号ID（扩展）
     */
    private Long modelId;

    /**
     * 型号名称（扩展）
     */
    private String modelName;

    /**
     * 角色ID（扩展）
     */
    private Long roleId;

    /**
     * 角色名称（扩展）
     */
    private String roleName;
}

