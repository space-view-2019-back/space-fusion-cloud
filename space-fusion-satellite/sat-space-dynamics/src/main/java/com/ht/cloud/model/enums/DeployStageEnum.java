package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 部署阶段枚举
 * 0-升轨 1-相位精控
 */
@Getter
@AllArgsConstructor
public enum DeployStageEnum {

    ASCENT(0, "升轨"),
    PHASE_PRECISION(1, "相位精控"),
    ;

    @JsonValue
    @EnumValue
    private final Integer code;
    private final String desc;

    @JsonCreator
    public static DeployStageEnum getEnum(Integer code) {
        if (code == null) {
            return null;
        }
        for (DeployStageEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        throw new IllegalArgumentException("未知的部署阶段 code: " + code + "，取值：0-升轨 1-相位精控");
    }

    public boolean isAscent() {
        return   ASCENT.equals(this);
    }
}
