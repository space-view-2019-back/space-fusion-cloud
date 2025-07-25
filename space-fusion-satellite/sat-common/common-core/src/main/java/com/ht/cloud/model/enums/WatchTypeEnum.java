package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WatchTypeEnum {

    DIRECT_INS_COM_BEFORE(11, "直接指令公共前判", 1),
    DIRECT_INS_COM_AFTER(12, "直接指令公共后判", 3),
    INDIRECT_INS_COM_BEFORE(21, "间接指令公共前判", 1),
    INDIRECT_INS_COM_AFTER(22, "间接指令公共后判", 3),
    PROGRAM_INS_BLOCK_COM_BEFORE(31, "程控指令块公共前判", 1),
    PROGRAM_INS_BLOCK_COM_AFTER(32, "程控指令块公共后判", 3),
    PROGRAM_DATA_BLOCK_COM_BEFORE(41, "程控数据块公共前判", 1),
    PROGRAM_DATA_BLOCK_COM_AFTER(42, "程控数据块公共后判", 3),
    DIRECT_INS_PRI_BEFORE(51, "指令私有前判", 2),
    DIRECT_INS_PRI_AFTER(52, "指令私有后判", 4),
    ERROR_INS_PRI_BEFORE(61, "故障指令私有前判", 2),
    ERROR_INS_PRI_AFTER(62, "故障指令私有后判", 4),
    ERROR_INS_GROUP_PRI_BEFORE(71, "故障指令组私有前判", 2),
    ERROR_INS_GROUP_PRI_AFTER(72, "故障指令组私有后判", 4),
    TELEMETRY_PARAM(101, "遥测参数判读规则", 0),
    CUSTOM_PARAM(111, "自定义参数判读规则", 0),
    ERROR_RULE(201, "故障判读规则", 0);


    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    private Integer sort;

    @JsonCreator
    public static WatchTypeEnum getEnum(Integer type) {
        WatchTypeEnum[] enums = WatchTypeEnum.values();
        for (WatchTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
