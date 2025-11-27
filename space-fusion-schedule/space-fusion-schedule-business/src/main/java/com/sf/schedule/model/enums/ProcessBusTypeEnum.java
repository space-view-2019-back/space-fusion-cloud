package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProcessBusTypeEnum {

    /**
     * 0 - 低代码业务
     */
    LOW_CODE_BUSINESS(0, "低代码业务");



    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ProcessBusTypeEnum getEnum(Integer type) {
        ProcessBusTypeEnum[] enums = ProcessBusTypeEnum.values();
        for (ProcessBusTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
