package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ThreadStatusEnum {

    NORMAL(0, "正常"),
    PAUSED(1, "暂停"),
    STOPPED(2, "停止");

    @JsonValue
    @EnumValue
    private final int value;

    private final String description;

    // 通过数值获取对应的枚举
    @JsonCreator
    public static ThreadStatusEnum fromValue(int value) {
        for (ThreadStatusEnum status : ThreadStatusEnum.values()) {
            if (status.value == value) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的状态值: " + value);
    }
}
