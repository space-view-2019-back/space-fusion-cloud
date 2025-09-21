package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum TaskNotifyTypeEnum {

    ADD(1, "新增圈次"),
    UPDATE(2, "调整圈次"),
    CANCEL(3, "取消圈次");

    @JsonValue
    @EnumValue
    private final Integer type;

    private final String desc;

    @JsonCreator
    public static TaskNotifyTypeEnum getEnum(Integer type) {
        for (TaskNotifyTypeEnum ety : TaskNotifyTypeEnum.values()) {
            if (ety.getType().equals(type)) {
                return ety;
            }
        }
        return null;
    }
}
