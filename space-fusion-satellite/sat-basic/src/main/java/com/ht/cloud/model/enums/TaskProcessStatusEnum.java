package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskProcessStatusEnum {

    /**
     * 0 - 未处理
     * 任务或请求已创建，但尚未开始处理。
     */
    PENDING(0, "未处理"),

    /**
     * 1 - 处理中
     * 任务或请求正在进行中。
     */
    PROCESSING(1, "处理中"),

    /**
     * 2 - 处理失败
     * 任务或请求在处理过程中发生错误，未能完成。
     */
    FAILURE(2, "处理失败"),

    /**
     * 3 - 处理成功
     * 任务或请求已成功完成。
     */
    SUCCESS(3, "处理成功");

    /**
     * 状态码
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 状态描述
     */
    private final String description;

    @JsonCreator
    public static TaskProcessStatusEnum getEnumByType(Integer code) {
        TaskProcessStatusEnum[] enums = TaskProcessStatusEnum.values();
        for (TaskProcessStatusEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }
}
