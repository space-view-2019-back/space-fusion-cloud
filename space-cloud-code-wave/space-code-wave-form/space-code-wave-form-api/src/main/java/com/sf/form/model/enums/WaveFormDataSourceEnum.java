package com.sf.form.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WaveFormDataSourceEnum {
    /**
     * WAVE_FORM - 默认本地
     */
    WAVE_FORM("WAVE_FORM", "低代码平台"),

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
    public static WaveFormDataSourceEnum getEnum(String source) {
        WaveFormDataSourceEnum[] enums = WaveFormDataSourceEnum.values();
        for (WaveFormDataSourceEnum temp : enums) {
            if (temp.getSource().equals(source)) {
                return temp;
            }
        }
        return null;
    }
}
