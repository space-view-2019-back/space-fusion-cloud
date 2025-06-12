package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamRecordStatusEnum {

    /**
     * 0 - 进行中
     */
    ING(0, "进行中"),


    /**
     * 1 - 已提交
     */
    SUBMIT(1, "已提交"),

    /**
     * 2 - 超时自动提交
     */
    TIMEOUT_SUBMIT(2, "超时自动提交"),

    /**
     * 3 - 批改完成
     */
    FINISH(3, "批改完成"),

    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ExamRecordStatusEnum getEnum(Integer status) {
        ExamRecordStatusEnum[] enums = ExamRecordStatusEnum.values();
        for (ExamRecordStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
