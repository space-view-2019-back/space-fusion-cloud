package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum WorkTypeEnum {
    /**
     * 研制
     */
    DEVELOP(0, "研制"),

    /**
     * AIT及飞控在轨
     */
    AIT_FLIGHT(1, "AIT及飞控在轨"),
    ;

    @Setter
    @JsonValue
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static DeptType getEnumByType(Integer type) {
        DeptType[] enums = DeptType.values();
        for (DeptType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
