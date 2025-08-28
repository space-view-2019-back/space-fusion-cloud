package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionUploadTypeEnum {

    NORMAL_UPLOAD(0, "正常上注"),
    SOFTWARE_UPLOAD(1, "软件上注");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static InstructionUploadTypeEnum getEnum(Integer type) {
        InstructionUploadTypeEnum[] enums = InstructionUploadTypeEnum.values();
        for (InstructionUploadTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
