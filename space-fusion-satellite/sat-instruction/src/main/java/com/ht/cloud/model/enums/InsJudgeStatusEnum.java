package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InsJudgeStatusEnum {

    WAIT(0, "处理中"),
    SUCCESS(1, "处理成功"),
    FAIL(2, "处理失败"),
    SKIP(3, "跳过处理");

    @JsonValue
    @EnumValue
    private Integer status;

    private String desc;

    @JsonCreator
    public static InsJudgeStatusEnum getEnum(Integer status) {
        InsJudgeStatusEnum[] enums = InsJudgeStatusEnum.values();
        for (InsJudgeStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }
}
