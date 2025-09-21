package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AuthRangeEnum {

    /**
     * 私人可见
     */
    PRIVATE(0),

    /**
     * 公开可见
     */
    PUBLIC(1),

    /**
     * 项目组可见
     */
    ASSIGN_TEAM(2),

    ;

    @EnumValue
    @JsonValue
    private Integer type;


    @JsonCreator
    public static AuthRangeEnum getEnum(Integer type) {
        AuthRangeEnum[] enums = AuthRangeEnum.values();
        for (AuthRangeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
