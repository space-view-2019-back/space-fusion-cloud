package com.sf.basic.model.dto.team;


import com.sf.basic.model.enums.PermissionAssignTypeEnum;
import com.sf.core.model.enums.PermissionTypeEnum;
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
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 项目组ID（传这个值是为了回显分配的权限）
     */
    private Long teamId;

    /**
     * 查询类型为：项目组成员必传
     */
    private Long userId;

    /**
     * 分配类型
     */
    @NotNull
    private PermissionAssignTypeEnum assignType;

    /**
     * 权限类型：
     * 0 资源
     * 3 参数
     * 6 指令
     */
    @NotNull
    private PermissionTypeEnum permissionType;

    /**
     * 卫星ID
     * 权限类型：为0时必传
     */
    private List<Long> satelliteIds;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

}
