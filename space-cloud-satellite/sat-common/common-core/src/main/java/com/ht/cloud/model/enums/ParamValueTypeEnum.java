package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 遥测参数工程值类型枚举类
 */
@AllArgsConstructor
public enum ParamValueTypeEnum {
    UNSIGNED_INTEGER(1, "无符号整型"),
    SIGNED_INTEGER(2, "有符号整型"),
    FLOAT(3, "浮点数"),
    DOUBLE(4, "双精度浮点数");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static ParamValueTypeEnum getEnumByType(Integer type) {
        ParamValueTypeEnum[] enums = ParamValueTypeEnum.values();
        for (ParamValueTypeEnum temp : enums) {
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
