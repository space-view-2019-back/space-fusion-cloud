package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WaveProcessRoleSourceEnum {

    /**
     * DEFAULT_BASIC - 默认Basic
     */
    DEFAULT_BASIC("DEFAULT_BASIC", "默认Basic"),

    /**
     * QUALITY_CONFIRM - 质量确认
     */
    QUALITY_CONFIRM("QUALITY_CONFIRM", "质量确认"),
    ;



    @EnumValue
    @JsonValue
    private final String source;   // 来源

    private final String desc;   // 描述


    @JsonCreator
    public static WaveProcessRoleSourceEnum getEnum(String source) {
        WaveProcessRoleSourceEnum[] enums = WaveProcessRoleSourceEnum.values();
        for (WaveProcessRoleSourceEnum temp : enums) {
            if (temp.getSource().equals(source)) {
                return temp;
            }
        }
        return null;
    }

}
