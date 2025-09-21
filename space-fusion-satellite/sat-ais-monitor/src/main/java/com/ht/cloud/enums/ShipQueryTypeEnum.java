package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ShipQueryTypeEnum {

    MMSI("MMSI"),
    IMO("IMO"),
    NAME("NAME"),
    CALL("CALL"),
    ;

    @EnumValue
    @JsonValue
    private String type;

    @JsonCreator
    public static ShipQueryTypeEnum getEnum(String type) {
        ShipQueryTypeEnum[] enums = ShipQueryTypeEnum.values();
        for (ShipQueryTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
