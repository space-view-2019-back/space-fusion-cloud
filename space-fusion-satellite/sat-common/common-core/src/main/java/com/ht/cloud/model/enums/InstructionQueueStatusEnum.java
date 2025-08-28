package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionQueueStatusEnum {
    STOPPED(0, "中止"),
    SUSPEND(1, "暂停"),
    NORMAL(2, "正常"),
    UN_START(3, "未开始");

    @JsonValue
    @EnumValue
    private Integer status;

    private String desc;

    @JsonCreator
    public static InstructionQueueStatusEnum getEnum(Integer status) {
        InstructionQueueStatusEnum[] enums = InstructionQueueStatusEnum.values();
        for (InstructionQueueStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        throw new IllegalArgumentException("未知的状态值: " + status);
    }
}