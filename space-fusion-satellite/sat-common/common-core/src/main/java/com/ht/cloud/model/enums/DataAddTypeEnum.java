package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DataAddTypeEnum {

    AUTO(0, "需要前后判"),
    UN_SEND(3, "仅记录"),
    MANUAL_SEND(4, "不需要前后判"),
    BLIND_SEND(5, "直接发送"),
    UPLOAD_SEND(6, "软件上注");

    @JsonValue
    @EnumValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static DataAddTypeEnum getEnum(Integer type) {
        DataAddTypeEnum[] enums = DataAddTypeEnum.values();
        for (DataAddTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
