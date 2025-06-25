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
public enum UserExtEmployeeTypeEnum {

    /**
     * 全职
     */
    FULL_TIME(1, "全职"),



    /**
     * 兼职
     */
    PART_TIME(2, "兼职"),



    /**
     * 实习
     */
    INTERNSHIP(3, "实习"),


    /**
     * 外派
     */
    OUTSOURCING(4, "外派"),


    /**
     * 临时工
     */
    TEMPORARY_WORKER(5, "临时工"),


    /**
     * 退休返聘
     */
    RETIRED_REHIRE(6, "退休返聘"),

    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static UserExtEmployeeTypeEnum getEnumByType(Integer type) {
        UserExtEmployeeTypeEnum[] enums = UserExtEmployeeTypeEnum.values();
        for (UserExtEmployeeTypeEnum temp : enums) {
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
