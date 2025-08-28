package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PermissionChangeTypeEnum {

    /**
     * 添加
     */
    ADD(0, "添加"),

    /**
     * 移除
     */
    REMOVE(1, "移除"),

    ;

    @JsonValue
    @EnumValue
    private Integer type;


    private String desc;

    @JsonCreator
    public static PermissionChangeTypeEnum getEnum(Integer type) {
        PermissionChangeTypeEnum[] enums = PermissionChangeTypeEnum.values();
        for (PermissionChangeTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
