package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MessageTypeEnum {

    EXIT_ENTRY(1, "出入境提醒"),
    STATION_MSG(2, "地面站信息"),
    SYS_VERSION(3, "版本信息"),
    PARAM_ERROR(4, "参数报错");

    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;

    @JsonCreator
    public static MessageTypeEnum getEntityByCode(Integer code) {
        for (MessageTypeEnum ety : MessageTypeEnum.values()) {
            if (ety.getValue().equals(code)) {
                return ety;
            }
        }
        return null;
    }
}
