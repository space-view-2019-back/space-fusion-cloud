package com.sf.basic.model.dto.permission;

import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.enums.PermissionChangeTypeEnum;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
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
    private ResourcePermissionTypeEnum type;

    /**
     * 更改类型
     */
    @NotNull
    private PermissionChangeTypeEnum changeType;

    /**
     * 卫星ID，资源授权时必传
     */
    private Long satelliteId;

    public RTeamPermission makeTeam(Long subjectId, Long assignedAt,Long systemId) {

        return new RTeamPermission(TeamMemberPermissionTypeEnum.TEAM, subjectId, assignedAt, satelliteId, type, Long.valueOf(dataId),systemId);
    }

    public RTeamPermission makeTeamMember(RTeamMember teamMember, Long assignedAt, Long systemId) {
        return new RTeamPermission(teamMember.getPermissionType(), teamMember.getId(), assignedAt, satelliteId, type, Long.valueOf(dataId),systemId);
    }

}
