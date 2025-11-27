package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WaveFormOptionSourceTypeEnum {

    /**
     * DEFAULT_LOCAL - 默认本地
     */
    DEFAULT_LOCAL("DEFAULT_LOCAL", "默认本地"),

    /**
     * REMOTE - 远程
     */
    REMOTE("REMOTE", "远程"),
    ;



    @EnumValue
    @JsonValue
    private final String source;   // 来源

    private final String desc;   // 描述


    @JsonCreator
    public static WaveFormOptionSourceTypeEnum getEnum(String source) {
        WaveFormOptionSourceTypeEnum[] enums = WaveFormOptionSourceTypeEnum.values();
        for (WaveFormOptionSourceTypeEnum temp : enums) {
            if (temp.getSource().equals(source)) {
                return temp;
            }
        }
        return null;
    }

}
