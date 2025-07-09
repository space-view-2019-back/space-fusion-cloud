package com.sf.core.model.enums;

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
public enum OfficeStatusEnum {


    /**
     * 在职
     */
    WORK(0),

    /**
     * 在职确认
     */
    CHECK_WORK(1),

    /**
     * 离职
     */
    LEAVE_OFFICE(2);

    @Setter
    @EnumValue
    private Integer type;

    @JsonCreator
    public static OfficeStatusEnum getEnumByType(Integer type) {
        OfficeStatusEnum[] enums = OfficeStatusEnum.values();
        for (OfficeStatusEnum temp : enums) {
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
