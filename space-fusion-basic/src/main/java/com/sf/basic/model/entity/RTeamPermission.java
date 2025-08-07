package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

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
@TableName("r_team_permission")
public class RTeamPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 主体类型（1-项目组；2-项目组成员 3 "项目组-部门"）
     */
    private TeamMemberPermissionTypeEnum subjectType;

    /**
     * 主体类型关联id，根据subject_type指向对应类型的表
     *      * subjectType=1： 为 teamId
     *      * subjectType=2 和 3 时： 为 r_team_member 的ID
     */
    private Long subjectId;

    /**
     * 分配该项目组成员权限的成员id，对应r_team_member表
     */
    private Long assignedAt;

    /**
     * 卫星id，对应b_satellite表
     */
    private Long satelliteId;

    /**
     * 权限类型（1-菜单/按钮资源；2-所有参数；3-指定包；4-指定参数；5-所有指令；6-指定指令组；7-指定指令；8-协议配置分系统）
     */
    private ResourcePermissionTypeEnum type;

    /**
     * 关联id，根据type指向对应类型的表
     */
    private Long referenceId;

    /**
     * 关联内容，type类型为文本时的关联内容
     */
    private String referenceContent;

    /**
     * 系统ID
     */
    private Long systemId;

    public ResourcePermissionTypeEnum groupType() {
        return type.getGroupType();
    }

    public RTeamPermission(TeamMemberPermissionTypeEnum subjectType, Long subjectId, Long assignedAt, Long satelliteId, ResourcePermissionTypeEnum type, Long referenceId, Long systemId) {
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.assignedAt = assignedAt;
        this.satelliteId = satelliteId;
        this.type = type;
        this.referenceId = referenceId;
        this.systemId = systemId;
    }

}
