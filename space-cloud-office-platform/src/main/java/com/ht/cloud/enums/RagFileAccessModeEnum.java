package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 知识库文件访问模式枚举
 */
@Getter
@AllArgsConstructor
public enum RagFileAccessModeEnum {
    /**
     * 查看模式（inline），无需审批权限校验
     */
    VIEW("view", "查看"),

    /**
     * 下载模式（attachment），需要审批权限校验和次数扣减
     */
    DOWN("down", "下载");

    @EnumValue
    @JsonValue
    private final String mode;

    private final String desc;

    /**
     * 根据mode获取枚举值
     *
     * @param mode mode值
     * @return 枚举值，如果不存在返回null
     */
    public static RagFileAccessModeEnum getByMode(String mode) {
        if (mode == null) {
            return null;
        }
        for (RagFileAccessModeEnum value : values()) {
            if (value.getMode().equalsIgnoreCase(mode)) {
                return value;
            }
        }
        return null;
    }
}