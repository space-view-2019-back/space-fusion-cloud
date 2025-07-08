package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TransCodingStatusEnum {


    /**
     * 0 - 进行中
     */
    ING(0),

    /**
     * 1 - 失败
     */
    FAIL(1),

    /**
     * 2 - 成功
     */
    SUCCESS(1),
    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码


    @JsonCreator
    public static TransCodingStatusEnum getEnum(Integer status) {
        TransCodingStatusEnum[] enums = TransCodingStatusEnum.values();
        for (TransCodingStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
