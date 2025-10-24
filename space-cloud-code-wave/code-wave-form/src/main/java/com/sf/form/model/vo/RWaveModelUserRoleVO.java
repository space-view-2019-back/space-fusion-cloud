package com.sf.form.model.vo;

import com.sf.form.model.entity.RWaveModelUserRole;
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
     * 用户姓名
     */
    private String userName;

    /**
     * 型号编码
     */
    private String modelCode;

    /**
     * 型号名称
     */
    private String modelName;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 创建人姓名
     */
    private String createByName;

    /**
     * 更新人姓名
     */
    private String updateByName;
}
