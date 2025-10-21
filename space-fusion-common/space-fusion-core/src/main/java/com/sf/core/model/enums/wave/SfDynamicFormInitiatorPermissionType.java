package com.sf.core.model.enums.wave;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SfDynamicFormInitiatorPermissionType {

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
    public static SfDynamicFormInitiatorPermissionType getEnum(Integer type) {
        SfDynamicFormInitiatorPermissionType[] enums = SfDynamicFormInitiatorPermissionType.values();
        for (SfDynamicFormInitiatorPermissionType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
