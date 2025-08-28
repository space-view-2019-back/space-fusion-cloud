package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionTypeEnum {

    DIRECT_INSTRUCTION(1, "直接指令", WatchTypeEnum.DIRECT_INS_COM_BEFORE, WatchTypeEnum.DIRECT_INS_COM_AFTER),
    INDIRECT_INSTRUCTION(2, "间接指令", WatchTypeEnum.INDIRECT_INS_COM_BEFORE, WatchTypeEnum.INDIRECT_INS_COM_AFTER),
    PROGRAM_CONTROL_INSTRUCTION_BLOCK(3, "程控指令块", WatchTypeEnum.PROGRAM_INS_BLOCK_COM_BEFORE, WatchTypeEnum.PROGRAM_INS_BLOCK_COM_AFTER),
    PROGRAM_CONTROL_DATA_BLOCK(4, "程控数据块", WatchTypeEnum.PROGRAM_DATA_BLOCK_COM_BEFORE, WatchTypeEnum.PROGRAM_DATA_BLOCK_COM_AFTER);

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    private WatchTypeEnum beforeWatch;

    private WatchTypeEnum afterWatch;

    @JsonCreator
    public static InstructionTypeEnum getEnum(Integer type) {
        InstructionTypeEnum[] enums = InstructionTypeEnum.values();
        for (InstructionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public static boolean checkExcelType(String desc) {
        return PROGRAM_CONTROL_INSTRUCTION_BLOCK.getDesc().equals(desc)
                || INDIRECT_INSTRUCTION.getDesc().equals(desc)
                || PROGRAM_CONTROL_DATA_BLOCK.getDesc().equals(desc);
    }

    public static InstructionTypeEnum getEnum(String desc) {
        InstructionTypeEnum[] enums = InstructionTypeEnum.values();
        for (InstructionTypeEnum temp : enums) {
            if (temp.getDesc().equals(desc)) {
                return temp;
            }
        }
        return null;
    }
}
