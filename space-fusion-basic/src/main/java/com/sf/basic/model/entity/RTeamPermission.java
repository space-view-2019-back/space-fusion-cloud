package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.model.enums.PermissionSubjectTypeEnum;
import com.sf.core.model.enums.PermissionTypeEnum;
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
     * 用户id，对应s_user表
     */
    private Long userId;

    /**
     * 主体类型（1-项目组；2-项目组成员）
     */
    private PermissionSubjectTypeEnum subjectType;

    /**
     * 主体类型关联id，根据subject_type指向对应类型的表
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
    private PermissionTypeEnum type;

    /**
     * 关联id，根据type指向对应类型的表
     */
    private Long referenceId;

    /**
     * 关联内容，type类型为文本时的关联内容
     */
    private String referenceContent;

    /**
     * 分组ID
     */
    private Long groupId;

    public PermissionTypeEnum groupType() {
        return type.getGroupType();
    }

    public RTeamPermission(Long userId, PermissionSubjectTypeEnum subjectType, Long subjectId, Long assignedAt, Long satelliteId, PermissionTypeEnum type, Long referenceId, Long groupId) {
        this.userId = userId;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.assignedAt = assignedAt;
        this.satelliteId = satelliteId;
        this.type = type;
        this.referenceId = referenceId;
        this.groupId = groupId;
    }

    public RTeamPermission(Long userId, PermissionSubjectTypeEnum subjectType, Long subjectId, Long assignedAt, Long satelliteId, PermissionTypeEnum type, String referenceContent, Long groupId) {
        this.userId = userId;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.assignedAt = assignedAt;
        this.satelliteId = satelliteId;
        this.type = type;
        this.referenceContent = referenceContent;
        this.groupId = groupId;
    }
}
