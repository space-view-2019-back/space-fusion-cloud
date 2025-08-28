package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum ConditionEnum {
    RANGE(1), // 在一定范围内
    STATUS(2); // 处于某状态

    @Setter
    @EnumValue
    private Integer type;

    @JsonCreator
    public static ConditionEnum getEnumByType(Integer type) {
        ConditionEnum[] enums = ConditionEnum.values();
        for (ConditionEnum temp : enums) {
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