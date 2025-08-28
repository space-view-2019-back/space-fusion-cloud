package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TemplateType {

    /**
     * 1. 指令模板
     */
    INSTRUCTION_TEMPLATE(1),

    /**
     * 2. 指令块模板
     */
    INSTRUCTION_BLOCK_TEMPLATE(2),

    /**
     * 3. 数据块模板
     */
    DATA_BLOCK_TEMPLATE(3),

    /**
     * 4. 数据块数据域模板
     */
    DATA_BLOCK_FIELD_TEMPLATE(4);

    @EnumValue
    @JsonValue
    // 成员变量
    private final int code;


    @JsonCreator
    // 根据 code 获取对应的模板类型
    public static TemplateType fromCode(int code) {
        for (TemplateType type : TemplateType.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的模板类型代码: " + code);
    }
}
