package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamTaskStatusEnum {

    /**
     * 0 - 未发布
     */
    UNPUBLISHED(0, "未发布"),


    /**
     * 1 - 已发布
     */
    PUBLISHED(1, "已发布"),

    /**
     * 2 - 已结束
     */
    END(2, "已结束");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ExamTaskStatusEnum getEnum(Integer status) {
        ExamTaskStatusEnum[] enums = ExamTaskStatusEnum.values();
        for (ExamTaskStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
