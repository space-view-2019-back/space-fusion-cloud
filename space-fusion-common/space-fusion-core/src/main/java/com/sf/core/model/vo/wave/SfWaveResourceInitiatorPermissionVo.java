package com.sf.core.model.vo.wave;

import com.sf.core.model.enums.wave.SfDynamicFormInitiatorPermissionType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SfWaveResourceInitiatorPermissionVo {

    private Long id;

    /**
     * 表单ID
     */
    private Long formId;

    /**
     * 权限类型：1=ALL（所有人）；2=SPECIFIC（指定成员/组织）
     */
    private SfDynamicFormInitiatorPermissionType permissionType;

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
}
