package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionInputType {
    /**
     * 1. 固定指令
     */
    FIXED_COMMAND(1),

    /**
     * 2. 可选指令
     */
    OPTIONAL_COMMAND(2),

    /**
     * 3. 用户输入指令
     */
    USER_INPUT_COMMAND(3);

    @EnumValue
    @JsonValue
    // 成员变量
    private final int code;


    @JsonCreator
    // 根据 code 获取对应的指令输入类型
    public static InstructionInputType fromCode(int code) {
        for (InstructionInputType type : InstructionInputType.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的指令输入类型代码: " + code);
    }
}
