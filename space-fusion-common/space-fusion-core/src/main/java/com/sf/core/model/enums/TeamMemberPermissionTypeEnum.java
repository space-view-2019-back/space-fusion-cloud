package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TeamMemberPermissionTypeEnum {

    /**
     * 组权限
     */
    TEAM(0, "组权限"),

    /**
     * 自定义用户权限
     */
    CUSTOM_USER(1, "自定义用户权限"),

    /**
     * 部门权限
     */
    CUSTOM_DEPT(2, "部门权限");

    /**
     * 类型的唯一标识符。
     */
    @JsonValue
    @EnumValue
    private Integer type;

    /**
     * 类型的描述信息。
     */
    @Getter
    private String desc;

    @JsonCreator
    public static TeamMemberPermissionTypeEnum getEnum(Integer type) {
        TeamMemberPermissionTypeEnum[] enums = TeamMemberPermissionTypeEnum.values();
        for (TeamMemberPermissionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
