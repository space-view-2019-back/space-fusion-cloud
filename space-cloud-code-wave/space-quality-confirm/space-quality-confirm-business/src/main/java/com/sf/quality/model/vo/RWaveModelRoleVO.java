package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelRole;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号绑定角色表VO
 *
 * @author Wh
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RWaveModelRoleVO extends RWaveModelRole {

    /**
     * 型号名称（扩展）
     */
    private String modelName;

    /**
     * 角色名称（扩展）
     */
    private String roleName;
}

