package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AisPushStatusEnum {

    WAIT(0, "等待推送"),
    HANDLE(1, "推送中"),
    SUCCESS(2, "推送成功"),
    FAIL(3, "推送失败");

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AisPushStatusEnum getEnum(Integer type) {
        AisPushStatusEnum[] enums = AisPushStatusEnum.values();
        for (AisPushStatusEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
