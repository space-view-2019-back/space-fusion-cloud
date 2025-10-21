package com.sf.core.model.vo.wave;

import lombok.Data;

@Data
public class SfWaveResourceVo {
    /**
     * 表单ID
     */
    private  Long formId;

    /**
     * 表单名称
     */
    private String formName;

    /**
     * 发起权限配置json
     */
    private String initPermissionInfo;

    /**
     * 管理员权限配置json
     */
    private String adminPermissionInfo;

    /**
     * 系统id
     */
    private Long systemId;

    /**
     * 表单分组ID
     */
    private Long GroupId;

    /**
     * 表单分组名称
     */
    private String GroupName;
}
