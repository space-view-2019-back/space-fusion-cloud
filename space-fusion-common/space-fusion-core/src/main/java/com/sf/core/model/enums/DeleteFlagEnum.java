package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DeleteFlagEnum {

    /**
     * 0: 正常
     */
    NORMAL(0),

    /**
     * 1: 删除
     */
    REMOVE(1),

    ;

    @JsonValue
    @EnumValue
    private Integer code;

    public static DeleteFlagEnum getEnumByType(Integer cdoe) {
        DeleteFlagEnum[] enums = DeleteFlagEnum.values();
        for (DeleteFlagEnum temp : enums) {
            if (temp.getCode().equals(cdoe)) {
                return temp;
            }
        }
        return null;
    }
}
