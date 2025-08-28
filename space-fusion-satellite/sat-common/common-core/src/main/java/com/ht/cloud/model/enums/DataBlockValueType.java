package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum DataBlockValueType {

    FIXED(1, "固定值"),
    SELECT(2, "可选值"),
    CUSTOM_INPUT(3, "自定义"),
    DATA_BLOCK(4, "数据块"),
    ANGLE_CONVERT(5, "角度转换"),
    INSTRUCTION(6, "指令码");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static DataBlockValueType getEnumByType(Integer type) {
        DataBlockValueType[] enums = DataBlockValueType.values();
        for (DataBlockValueType temp : enums) {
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
