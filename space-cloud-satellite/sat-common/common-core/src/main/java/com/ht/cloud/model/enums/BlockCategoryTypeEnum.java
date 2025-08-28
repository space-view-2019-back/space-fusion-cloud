package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum BlockCategoryTypeEnum {

    /**
     * 1. 指令块
     */
    INSTRUCTION_BLOCK(1),

    /**
     * 2. 数据块
     */
    DATA_BLOCK(2);

    @EnumValue
    @JsonValue
    private final Integer type;


    @JsonCreator
    public static BlockCategoryTypeEnum getEnum(Integer type) {
        BlockCategoryTypeEnum[] enums = BlockCategoryTypeEnum.values();
        for (BlockCategoryTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
