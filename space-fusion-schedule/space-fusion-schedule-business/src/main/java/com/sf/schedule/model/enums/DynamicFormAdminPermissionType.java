package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DynamicFormAdminPermissionType {

    /**
     * 1=ALL_OA_ADMIN（全部OA管理员）
     */
    ALL_OA_ADMIN(1, "全部OA管理员"),

    /**
     * 2=SPECIFIC_OA_ADMIN（指定OA管理员）
     */
    SPECIFIC_OA_ADMIN(2, "指定OA管理员"),
    ;



    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static DynamicFormAdminPermissionType getEnum(Integer type) {
        DynamicFormAdminPermissionType[] enums = DynamicFormAdminPermissionType.values();
        for (DynamicFormAdminPermissionType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
