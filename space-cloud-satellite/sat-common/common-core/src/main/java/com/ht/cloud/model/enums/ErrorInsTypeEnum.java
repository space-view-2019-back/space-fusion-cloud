package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorInsTypeEnum {

    ERROR_INS(1, "故障指令"),
    BRANCH(2, "条件分支"),
    GROUP(3, "指令组");


    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static ErrorInsTypeEnum getEnum(Integer type) {
        ErrorInsTypeEnum[] enums = ErrorInsTypeEnum.values();
        for (ErrorInsTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
