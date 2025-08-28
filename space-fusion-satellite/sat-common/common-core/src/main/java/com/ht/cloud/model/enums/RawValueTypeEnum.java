package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 遥测参数源码值类型枚举类
 */
@AllArgsConstructor
public enum RawValueTypeEnum {
    FLOAT(65, "浮点"),
    DOUBLE(66, "双精度"),
    UNSIGNED_INTEGER(68, "无符号整形"),
    SIGNED_INTEGER(73, "有符号整形");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static RawValueTypeEnum getEnumByType(Integer type) {
        RawValueTypeEnum[] enums = RawValueTypeEnum.values();
        for (RawValueTypeEnum temp : enums) {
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
