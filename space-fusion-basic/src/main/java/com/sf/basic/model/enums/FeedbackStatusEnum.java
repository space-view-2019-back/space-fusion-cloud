package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FeedbackStatusEnum {

    /**
     * 开启
     */
    OPEN(0, "开启"),

    /**
     * 同意
     */
    ACCEPT(1, "同意"),

    /**
     * 拒绝
     */
    REJECT(2, "拒绝"),

    /**
     * 开发中
     */
    DEV_ING(3, "开发中"),

    /**
     * 完成
     */
    COMPLETE(4, "完成");

    @JsonValue
    @EnumValue
    private Integer status;

    private String desc;

    @JsonCreator
    public static FeedbackStatusEnum getEnum(Integer status) {
        FeedbackStatusEnum[] enums = FeedbackStatusEnum.values();
        for (FeedbackStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }
}
