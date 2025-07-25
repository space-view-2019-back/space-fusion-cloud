package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum TimeTypeEnum {
    /**
     * 星上时间
     */
    SATELLITE_TIME(0),
    /**
     * 入库时间
     */
    INSERT_TIME(1);

    @Setter
    @EnumValue
    private Integer type;

    @JsonCreator
    public static TimeTypeEnum getEnumByType(Integer type) {
        TimeTypeEnum[] enums = TimeTypeEnum.values();
        for (TimeTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }

}



