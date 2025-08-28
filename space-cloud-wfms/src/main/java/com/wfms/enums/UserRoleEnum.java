package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.wfms.constant.UserRoleGlobalConstant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum UserRoleEnum {

    NODE_DUTY(UserRoleGlobalConstant.NODE_DUTY, "节点责任人"),
    NODE_APPROVE(UserRoleGlobalConstant.NODE_APPROVE, "节点审核"),
    SYS_MANAGE(UserRoleGlobalConstant.SYS_MANAGE, "系统管理"),
    PROCESS_PREVIEW(UserRoleGlobalConstant.PROCESS_PREVIEW, "流程预览"),
    COMMON_USER(UserRoleGlobalConstant.COMMON_USER, "普通用户"),
    ;

    @EnumValue
    private String type;

    @Setter
    private String desc;

    @JsonCreator
    public static UserRoleEnum getEnumByType(String type) {
        UserRoleEnum[] enums = UserRoleEnum.values();
        for (UserRoleEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public String getType() {
        return type;
    }
}
