package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum HolidayType {

    WORK(0, "工作日"),
    HOLIDAY(1, "节假日"),
    WEEK_END(2, "双休日"),
    COM_DAY_OFF(3, "调休日（上班）"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static HolidayType getEnumByType(Integer type) {
        HolidayType[] enums = HolidayType.values();
        for (HolidayType temp : enums) {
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

    public boolean isWork() {
        return WORK.equals(this) || COM_DAY_OFF.equals(this);
    }
}
