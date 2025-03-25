package com.sf.basic.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.validation.ValidEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PermissionAssignTypeEnum {

    /**
     * 项目组
     */
    TEAM(0, "项目组"),

    /**
     * 项目子组
     */
    CHILD_TEAM(1, "项目子组"),

    /**
     * 项目组组长
     */
    TEAM_MEMBER_LEADER(2, "项目组组长"),

    /**
     * 项目组成员
     */
    TEAM_MEMBER(3, "项目组成员"),

    /**
     * 项目组查询
     */
    TEAM_QUERY(4, "项目组查询"),
    ;

    @JsonValue
    @ValidEnum
    private Integer type;

    private String desc;

    @JsonCreator
    public static PermissionAssignTypeEnum getEnum(Integer type) {
        PermissionAssignTypeEnum[] enums = PermissionAssignTypeEnum.values();
        for (PermissionAssignTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
