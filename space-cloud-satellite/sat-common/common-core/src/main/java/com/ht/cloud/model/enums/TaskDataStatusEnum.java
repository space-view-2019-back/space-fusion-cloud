package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum TaskDataStatusEnum {
    WAITING(0, "未处理", "wait"),
    HANDLING(1, "处理中", "process"),
    HANDLE_SUCCESS(2, "处理成功", "success"),
    HANDLE_FAIL(3, "处理失败", "error");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @Getter
    @Setter
    private String stepType;

    @JsonCreator
    public static TaskDataStatusEnum getEnumByType(Integer type) {
        TaskDataStatusEnum[] enums = TaskDataStatusEnum.values();
        for (TaskDataStatusEnum temp : enums) {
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
