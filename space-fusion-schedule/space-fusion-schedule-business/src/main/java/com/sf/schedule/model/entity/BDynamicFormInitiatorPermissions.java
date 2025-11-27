package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.schedule.model.dto.DynamicFormInitiatorPermissionsDTO;
import com.sf.schedule.model.enums.DynamicFormInitiatorPermissionType;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 动态表单发起权限表
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_dynamic_form_initiator_permissions")
public class BDynamicFormInitiatorPermissions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 权限记录主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 表单ID
     */
    private Long formId;

    /**
     * 权限类型：1=ALL（所有人）；2=SPECIFIC（指定成员/组织）
     */
    private DynamicFormInitiatorPermissionType permissionType;

    /**
     * 指定用户ID
     */
    private Long userId;

    /**
     * 指定组织ID
     */
    private Long deptId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    public DynamicFormInitiatorPermissionsDTO convertToDTO() {
        DynamicFormInitiatorPermissionsDTO dto = new DynamicFormInitiatorPermissionsDTO();
        dto.setPermissionType(this.permissionType);
        dto.setUserId(this.userId);
        dto.setDeptId(this.deptId);
        return dto;
    }
}
