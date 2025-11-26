package com.sf.basic.model.vo.role;

import com.sf.basic.model.entity.DRole;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 角色VO
 * 用于前端展示角色信息
 *
 * @author Wh
 * @since 2025-01-27
 */
@Data
@Accessors(chain = true)
public class RoleVO {

    /**
     * 角色ID
     */
    private Long id;

    /**
     * 钉钉角色ID
     */
    private String dingRoleId;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 角色组ID
     */
    private Long roleGroupId;

    /**
     * 是否必邀角色
     */
    private Boolean isNecessary;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 角色状态 0-禁用 1-启用
     */
    private Integer status;

    /**
     * 角色下的用户列表
     */
    private List<UserBasicInfoVo> users;

    /**
     * 转换为VO
     */
    public static RoleVO transVo(DRole role) {
        if (role == null) {
            return null;
        }
        return new RoleVO()
                .setId(role.getId())
                .setDingRoleId(role.getDingRoleId())
                .setRoleName(role.getRoleName())
                .setRoleGroupId(role.getRoleGroupId())
                .setIsNecessary(role.getIsNecessary())
                .setDescription(role.getDescription())
                .setStatus(role.getStatus());
    }
}
