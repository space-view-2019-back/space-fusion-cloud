package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ScheduleMessageBusTypeEnum {

    /**
     * 1=BEFORE_TRAINING_END（课程培训结束前通知）
     */
    BEFORE_TRAINING_END(1, "课程培训结束前通知"),
    ;



    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ScheduleMessageBusTypeEnum getEnum(Integer type) {
        ScheduleMessageBusTypeEnum[] enums = ScheduleMessageBusTypeEnum.values();
        for (ScheduleMessageBusTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
