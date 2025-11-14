package com.sf.form.model.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.sf.form.model.entity.BDynamicFormAdminPermissions;
import com.sf.form.model.entity.BDynamicFormInitiatorPermissions;
import com.sf.form.model.enums.DynamicFormAdminPermissionType;
import com.sf.form.model.enums.DynamicFormInitiatorPermissionType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * <p>
 * 动态表单发起权限表
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
@Data
public class BDynamicFormAdminPermissionsDTO {

    /**
     * 权限类型：1=ALL_OA_ADMIN（全部OA管理员）；2=SPECIFIC_OA_ADMIN（指定OA管理员）
     */
    private DynamicFormAdminPermissionType permissionType;

    /**
     * 指定管理员用户ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /**
     * 将DynamicFormInitiatorPermissionsDTO转换为BDynamicFormInitiatorPermissions
     *
     * @param formId 表单ID
     * @return BDynamicFormInitiatorPermissions对象
     */
    public BDynamicFormAdminPermissions convertToEntity(Long formId) {
        BDynamicFormAdminPermissions entity = new BDynamicFormAdminPermissions();
        entity.setFormId(formId);
        entity.setPermissionType(this.permissionType);
        entity.setUserId(this.userId);
        entity.setCreatedAt(LocalDateTime.now());
        return entity;
    }
}
