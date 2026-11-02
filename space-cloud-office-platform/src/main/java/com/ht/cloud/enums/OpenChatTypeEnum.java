package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 对外聊天服务业务类型枚举
 */
@Getter
@AllArgsConstructor
public enum OpenChatTypeEnum {

    /**
     * s - 卫星运管
     */
    SATELLITE_OPERATION("s", "卫星运管"),
    ;

    @EnumValue
    @JsonValue
    private final String code;

    private final String desc;

    /**
     * 根据code获取枚举值
     *
     * @param code code值（小写）
     * @return 枚举值，不存在返回null
     */
    @JsonCreator
    public static OpenChatTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (OpenChatTypeEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
