package com.sf.core.model.bo.user;

import com.fasterxml.jackson.annotation.JsonIgnore;

import com.sf.core.model.enums.UserRoleEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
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

    private Set<Long> systems;

    @JsonIgnore
    private UserRoleEnum role;

    private String avatar;

    private boolean commonUser;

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
        this.systems = new HashSet<>();
        this.commonUser = UserRoleEnum.COMMON.equals(getRole());
    }
}
