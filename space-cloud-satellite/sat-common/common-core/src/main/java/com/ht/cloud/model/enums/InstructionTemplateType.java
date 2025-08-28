package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionTemplateType {

    DATA_TRANS(1, "数传"),
    IMAGE(2, "成像"),
    OTHER(3, "其他"),
    LOAD_TASK(4, "载荷任务"),
    LOAD_WORK(5, "载荷工作");

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static InstructionTemplateType getEnum(Integer type) {
        InstructionTemplateType[] enums = InstructionTemplateType.values();
        for (InstructionTemplateType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public static InstructionTemplateType getEnum(String desc) {
        InstructionTemplateType[] enums = InstructionTemplateType.values();
        for (InstructionTemplateType temp : enums) {
            if (temp.getDesc().equals(desc)) {
                return temp;
            }
        }
        return null;
    }
}
