package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum DeptShowTypeEnum {

    /**
     * 基础列表
     */
    BASIC(0),
    /**
     * 花名册列表
     */
    USER_LIST(1),
    /**
     * 用户选择列表
     */
    USER_SELECT(2),
    ;

    @Setter
    @EnumValue
    private Integer type;



    @JsonCreator
    public static DeptShowTypeEnum getEnumByType(Integer type) {
        DeptShowTypeEnum[] enums = DeptShowTypeEnum.values();
        for (DeptShowTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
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
