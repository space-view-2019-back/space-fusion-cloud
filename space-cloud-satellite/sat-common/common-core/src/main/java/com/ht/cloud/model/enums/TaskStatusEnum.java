package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskStatusEnum {

    NORMAL(1, "正常"),
    CANCEL(2, "取消"),
    UN_EDIT(3, "不可编辑");

    @JsonValue
    @EnumValue
    private Integer status;
    private String desc;

    @JsonCreator
    public static TaskStatusEnum getEnumByType(Integer status) {
        TaskStatusEnum[] enums = TaskStatusEnum.values();
        for (TaskStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }
}
