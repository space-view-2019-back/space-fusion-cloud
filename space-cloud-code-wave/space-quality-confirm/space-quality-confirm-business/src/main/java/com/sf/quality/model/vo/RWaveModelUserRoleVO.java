package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelUserRole;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户型号角色关联表VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RWaveModelUserRoleVO extends RWaveModelUserRole {

    /**
     * 型号名称（扩展）
     */
    private String modelName;

    /**
     * 角色名称（扩展）
     */
    private String roleName;
}
