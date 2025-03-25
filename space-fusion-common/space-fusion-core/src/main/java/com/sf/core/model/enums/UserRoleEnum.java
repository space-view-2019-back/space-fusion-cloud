package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum UserRoleEnum {

    /**
     * 管理员
     */
    ADMIN(0, "管理员"),

    /**
     * 子管理员
     */
    SUB_ADMIN(1, "子管理员"),

    /**
     * 普通用户
     */
    COMMON(2, "普通用户");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static UserRoleEnum getEnumByType(Integer type) {
        UserRoleEnum[] enums = UserRoleEnum.values();
        for (UserRoleEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
