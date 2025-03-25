package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ActiveStatusEnum {

    /**
     * 未激活
     */
    INACTIVE(0, "未激活"),

    /**
     * 激活
     */
    ACTIVE(1, "激活");

    @JsonValue
    @EnumValue
    private Integer status;

    private String description;

    @JsonCreator
    public static ActiveStatusEnum getEnum(Integer status) {
        ActiveStatusEnum[] enums = ActiveStatusEnum.values();
        for (ActiveStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }
}
