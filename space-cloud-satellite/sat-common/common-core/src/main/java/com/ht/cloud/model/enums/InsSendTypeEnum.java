package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InsSendTypeEnum {

    AUTO(1, "需要前后判"),
    UN_SEND(3, "仅记录"),
    BLIND_SEND(5, "直接发送"),
    UPLOAD_SEND(6, "软件上注");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static InsSendTypeEnum getEnum(Integer type) {
        InsSendTypeEnum[] enums = InsSendTypeEnum.values();
        for (InsSendTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
