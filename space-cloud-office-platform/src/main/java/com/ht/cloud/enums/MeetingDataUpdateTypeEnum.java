package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingDataUpdateTypeEnum {


    /**
     * 单用户替换
     */
    REPLACE_USER(0),
    /**
     * 所有用户替换
     */
    REPLACE_ALL_USER(1),
    /**
     * 单行内容替换
     */
    REPLACE_LINE_CONTENT(2),
    /**
     * 批量替换
     */
    REPLACE_ALL_CONTENT(3);


    @EnumValue
    @JsonValue
    private final Integer type;


    @JsonCreator
    public static MeetingDataUpdateTypeEnum getEnum(Integer type) {
        MeetingDataUpdateTypeEnum[] enums = MeetingDataUpdateTypeEnum.values();
        for (MeetingDataUpdateTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
