package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum PermissionSubjectTypeEnum {
    TEAM(1, "项目组"),
    TEAM_MEMBER(2, "项目组成员"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static PermissionSubjectTypeEnum getEnum(Integer type) {
        PermissionSubjectTypeEnum[] enums = PermissionSubjectTypeEnum.values();
        for (PermissionSubjectTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
