package com.sf.form.model.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.sf.form.model.entity.BDynamicFormInitiatorPermissions;
import com.sf.form.model.enums.DynamicFormInitiatorPermissionType;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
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
public class DynamicFormInitiatorPermissionsDTO {
    /**
     * 权限类型：1=ALL（所有人）；2=SPECIFIC（指定成员/组织）
     */
    private DynamicFormInitiatorPermissionType permissionType;

    /**
     * 指定用户ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /**
     * 指定组织ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 将DynamicFormInitiatorPermissionsDTO转换为BDynamicFormInitiatorPermissions
     *
     * @param formId 表单ID
     * @return BDynamicFormInitiatorPermissions对象
     */
    public BDynamicFormInitiatorPermissions convertToEntity(Long formId) {
        BDynamicFormInitiatorPermissions entity = new BDynamicFormInitiatorPermissions();
        entity.setFormId(formId);
        entity.setPermissionType(this.permissionType);
        entity.setUserId(this.userId);
        entity.setDeptId(this.orgId);
        entity.setCreatedAt(LocalDateTime.now());
        return entity;
    }
}
