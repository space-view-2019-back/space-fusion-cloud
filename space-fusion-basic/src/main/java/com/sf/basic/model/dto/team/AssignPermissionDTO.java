package com.sf.basic.model.dto.team;

import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignPermissionDTO extends AssignPermissionInfoDTO {
    /**
     * 权限ID
     */
    @NotEmpty
    private List<Long> permissionIds;

    /**
     * 权限类型
     */
    @NotNull
    private TeamMemberPermissionTypeEnum permissionType;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

    private boolean update;

}
