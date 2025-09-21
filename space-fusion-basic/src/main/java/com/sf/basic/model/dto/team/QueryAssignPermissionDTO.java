package com.sf.basic.model.dto.team;


import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryAssignPermissionDTO {

    /**
     * 项目组ID（传这个值是为了回显分配的权限）
     */
    @NotNull
    private Long permissionId;

    /**
     * 分配类型
     */
    @NotNull
    private TeamMemberPermissionTypeEnum permissionType;

    /**
     * 权限类型：
     * 0 资源
     * 3 参数
     * 6 指令
     */
    @NotNull
    private ResourcePermissionTypeEnum resourceType;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

//
//    /**
//     * 卫星ID
//     */
//    private Long satelliteId;
//    /**
//     * 卫星ID
//     * 权限类型：为0时必传
//     */
//    private List<Long> satelliteIds;
//


}
