package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProcessTechGroupTypeEnum {

    TRIANGLE("triangle", "三角形"),
    STAR("star", "五角形"),
    SQUARE("square", "矩形");

    @JsonValue
    @EnumValue
    private String code;

    private String desc;

    @JsonCreator
    public static ProcessTechGroupTypeEnum getEnum(String code) {
        ProcessTechGroupTypeEnum[] enums = ProcessTechGroupTypeEnum.values();
        for (ProcessTechGroupTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
