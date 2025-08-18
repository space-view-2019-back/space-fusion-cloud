package com.sf.basic.model.dto.user;


import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.UserRoleEnum;
import lombok.Data;

import java.util.List;

@Data
public class QueryRosterUserDTO {


    /**
     * 查询key
     */
    private String queryKey;


    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 用户状态
     */
    private UserStatusEnum status;

    /**
     * 角色
     */
    private UserRoleEnum role;

    /**
     * 在职状态
     */
    private OfficeStatusEnum officeStatus;

    /**
     * 用户id List
     */
    private List<Long> userIdList;

}
