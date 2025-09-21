package com.sf.basic.model.vo.role;

import com.sf.basic.model.entity.DRoleGroup;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 角色组VO
 * 用于前端展示角色组及其下的角色列表
 *
 * @author Wh
 * @since 2025-01-27
 */
@Data
@Accessors(chain = true)
public class RoleGroupVO {

    /**
     * 角色组ID
     */
    private Long id;

    /**
     * 钉钉角色组ID
     */
    private String dingGroupId;

    /**
     * 角色组名称
     */
    private String groupName;

    /**
     * 角色组描述
     */
    private String description;

    /**
     * 状态 0-禁用 1-启用
     */
    private Integer status;

    /**
     * 角色列表
     */
    private List<RoleVO> roles;

    /**
     * 转换为VO
     */
    public static RoleGroupVO transVo(DRoleGroup roleGroup) {
        if (roleGroup == null) {
            return null;
        }
        return new RoleGroupVO()
                .setId(roleGroup.getId())
                .setDingGroupId(roleGroup.getDingGroupId())
                .setGroupName(roleGroup.getGroupName())
                .setDescription(roleGroup.getDescription())
                .setStatus(roleGroup.getStatus());
    }
}
