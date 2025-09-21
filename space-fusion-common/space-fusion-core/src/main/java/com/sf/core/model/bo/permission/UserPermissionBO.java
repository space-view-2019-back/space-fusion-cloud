package com.sf.core.model.bo.permission;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import lombok.Data;


@Data
public class UserPermissionBO {

    /**
     * 卫星id，对应b_satellite表
     */
    @JsonIgnore
    private Long satelliteId;

    /**
     * 权限类型（1-菜单/按钮资源；2-所有参数；3-指定包；4-指定参数；5-所有指令；6-指定指令组；7-指定指令；8-协议配置分系统）
     */
    private ResourcePermissionTypeEnum type;

    /**
     * 关联id，根据type指向对应类型的表
     */
    private Long referenceId;


    public ResourcePermissionTypeEnum groupType() {
        return type.getGroupType();
    }

}
