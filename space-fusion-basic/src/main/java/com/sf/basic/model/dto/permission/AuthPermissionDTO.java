package com.sf.basic.model.dto.permission;

import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.enums.PermissionChangeTypeEnum;
import com.sf.basic.model.enums.PermissionSubjectTypeEnum;
import com.sf.core.model.enums.PermissionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class AuthPermissionDTO {

    /**
     * ID (删除的时候传)
     */
    @NotBlank
    private Long id;

    /**
     * 数据ID
     */
    @NotBlank
    private String dataId;

    /**
     * 权限类型
     */
    @NotNull
    private PermissionTypeEnum type;

    /**
     * 更改类型
     */
    @NotNull
    private PermissionChangeTypeEnum changeType;

    /**
     * 卫星ID，资源授权时必传
     */
    private Long satelliteId;

    public RTeamPermission makeTeam(Long subjectId, Long assignedAt) {
        // 分系统数据处理
        if (PermissionTypeEnum.SYSTEM_GROUP.equals(type)) {
            return new RTeamPermission(null, PermissionSubjectTypeEnum.TEAM, subjectId, assignedAt, satelliteId, type, dataId, subjectId);
        }
        return new RTeamPermission(null, PermissionSubjectTypeEnum.TEAM, subjectId, assignedAt, satelliteId, type, Long.valueOf(dataId), subjectId);
    }

    public RTeamPermission makeTeamMember(Long userId, Long subjectId, Long assignedAt) {
        // 分系统数据处理
        if (PermissionTypeEnum.SYSTEM_GROUP.equals(type)) {
            return new RTeamPermission(userId, PermissionSubjectTypeEnum.TEAM_MEMBER, subjectId, assignedAt, satelliteId, type, dataId, subjectId);
        }
        return new RTeamPermission(userId, PermissionSubjectTypeEnum.TEAM_MEMBER, subjectId, assignedAt, satelliteId, type, Long.valueOf(dataId), subjectId);
    }

}
