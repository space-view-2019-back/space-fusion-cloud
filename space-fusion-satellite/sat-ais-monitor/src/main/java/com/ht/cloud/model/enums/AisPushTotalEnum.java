package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.temporal.ChronoUnit;

@Getter
@AllArgsConstructor
public enum AisPushTotalEnum {

    HOUR(1, "小时", "dd日HH", ChronoUnit.HOURS),
    DAY(2, "天", "MM月dd", ChronoUnit.DAYS),
    MONTH(3, "月", "yyyy-MM", ChronoUnit.MONTHS),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    private String pattern;

    private ChronoUnit unit;

    @JsonCreator
    public static AisPushTotalEnum getEnum(Integer type) {
        AisPushTotalEnum[] enums = AisPushTotalEnum.values();
        for (AisPushTotalEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
