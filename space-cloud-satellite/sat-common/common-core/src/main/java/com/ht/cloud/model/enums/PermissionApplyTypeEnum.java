package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum PermissionApplyTypeEnum {

    ROLE(1, "角色"),
    PARAM_SATELLITE(2, "卫星/参数"),
    RESOURCE(3, "资源");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static PermissionApplyTypeEnum getEnum(Integer type) {
        PermissionApplyTypeEnum[] enums = PermissionApplyTypeEnum.values();
        for (PermissionApplyTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }

}
