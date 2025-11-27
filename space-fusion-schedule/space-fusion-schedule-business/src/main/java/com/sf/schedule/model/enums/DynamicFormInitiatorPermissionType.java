package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DynamicFormInitiatorPermissionType {

    /**
     * 1=ALL（所有人）
     */
    ALL(1, "所有人"),


    /**
     * 2=SPECIFIC（指定成员/组织）
     */
    SPECIFIC(2, "指定成员/组织"),

    ;



    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static DynamicFormInitiatorPermissionType getEnum(Integer type) {
        DynamicFormInitiatorPermissionType[] enums = DynamicFormInitiatorPermissionType.values();
        for (DynamicFormInitiatorPermissionType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
