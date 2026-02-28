package com.sf.core.model.vo.user;

import lombok.Data;

@Data
public class SysUserDeptVO {

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 部门id
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String deptName;

}
