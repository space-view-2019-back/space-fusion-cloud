package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发送验证码标识枚举
 */
@Getter
@AllArgsConstructor
public enum SmsDisabledEnum {

    /**
     * 正常发送
     */
    NORMAL(0, "正常"),

    /**
     * 禁用发送
     */
    DISABLED(1, "禁用");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static SmsDisabledEnum getEnumByType(Integer type) {
        SmsDisabledEnum[] enums = SmsDisabledEnum.values();
        for (SmsDisabledEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

}