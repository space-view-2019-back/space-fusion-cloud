package com.sf.core.model.bo.user;

import com.fasterxml.jackson.annotation.JsonIgnore;

import com.sf.core.model.enums.UserRoleEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUserInfo {

    private Long userId;

    private String username;

    private String department;

    private Long deptId;

    private String position;

    @JsonIgnore
    private UserRoleEnum role;

    private String avatar;

    /**
     * 是否未超级管理员
     */
    private boolean superAdmin;

    /**
     * 通用权限的系统单
     */
    private Set<Long> commonSystemSet;

    /**
     * 管理权限的系统
     */
    private Set<String> adminSystemSet;

    @Override
    public String toString() {
        return String.format("%s[%s]", userId, username);
    }

    public LoginUserInfo(Long userId, String username, String department, String position, UserRoleEnum role) {
        this.userId = userId;
        this.username = username;
        this.department = department;
        this.position = position;
        this.role = role;
        this.adminSystemSet = new HashSet<>();
        this.superAdmin = UserRoleEnum.ADMIN.equals(getRole());
    }

    public LoginUserInfo transVo() {
        LoginUserInfo loginUserInfo = new LoginUserInfo(userId, username, department, position, null);
        loginUserInfo.setAvatar(avatar);
        loginUserInfo.setSuperAdmin(superAdmin);
        loginUserInfo.setAdminSystemSet(adminSystemSet);
        return loginUserInfo;
    }


}
