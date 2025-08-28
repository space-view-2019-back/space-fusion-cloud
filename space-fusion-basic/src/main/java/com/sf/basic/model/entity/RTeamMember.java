package com.sf.basic.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_team_member")
public class RTeamMember implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 项目组id，对应b_team表
     */
    private Long teamId;

    /**
     * user = true ,用户id，对应s_user表
     * user = false ,部门ID，对应s_dept表
     */
    private Long refId;

    /**
     * 对应每个项目组ID
     */
    private Long groupId;

    /**
     * 是否为用户
     */
    private boolean userFlag;

    /**
     * 用户类型
     */
    private UserRoleEnum userRole;

    /**
     * 权限类型
     */
    private TeamMemberPermissionTypeEnum permissionType;

    /**
     * 项目组成员标签
     */
    private String tags;

    /**
     * 用户被邀请进项目组的时间
     */
    private LocalDateTime invitedAt;

    /**
     * 邀请该项目成员的用户id，对应s_user表
     */
    private Long invitedBy;

    /**
     * 层级（缓存）
     */
    private Integer level = 1;

    /**
     * 系统ID
     */
    private Long systemId;

    public RTeamMember(BTeam team, Long refId, Long invitedBy,boolean userFlag) {
        this.id = IdUtil.getSnowflakeNextId();
        this.teamId = team.getId();
        this.systemId = team.getSystemId();
        this.groupId = team.getGroupId();
        this.refId = refId;
        this.userFlag = userFlag;
        this.invitedBy = invitedBy;
        this.invitedAt = LocalDateTime.now();
        this.userRole = UserRoleEnum.COMMON;
        this.permissionType = userFlag ? TeamMemberPermissionTypeEnum.TEAM:TeamMemberPermissionTypeEnum.CUSTOM_DEPT;
    }
}
