package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.schedule.model.enums.DynamicFormAdminPermissionType;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 动态表单管理员权限表
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_dynamic_form_admin_permissions")
public class BDynamicFormAdminPermissions implements Serializable {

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
     * 权限类型：1=ALL_OA_ADMIN（全部OA管理员）；2=SPECIFIC_OA_ADMIN（指定OA管理员）
     */
    private DynamicFormAdminPermissionType permissionType;

    /**
     * 指定管理员用户ID
     */
    private Long userId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
