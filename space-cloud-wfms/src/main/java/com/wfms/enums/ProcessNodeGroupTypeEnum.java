package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProcessNodeGroupTypeEnum {

    GROUP("group", "分组", 3),
    CARD("card", "卡片", 1),
    BRANCH("branch", "分支", 2);

    @JsonValue
    @EnumValue
    private String code;

    private String desc;

    private Integer type;

    @JsonCreator
    public static ProcessNodeGroupTypeEnum getEnum(String code) {
        ProcessNodeGroupTypeEnum[] enums = ProcessNodeGroupTypeEnum.values();
        for (ProcessNodeGroupTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
