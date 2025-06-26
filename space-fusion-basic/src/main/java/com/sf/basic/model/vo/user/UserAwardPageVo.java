package com.sf.basic.model.vo.user;

import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.entity.SUserAward;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
public class UserAwardPageVo extends SUserAward {
    /**
     * 用户名
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 部门
     */
    private String department;

    /**
     * 职位
     */
    private String position;
}
