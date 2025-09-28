package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiUserCommentReviewTypeEnum {

    /**
     * 0: 直接确认
     */
    DIRECT_CONFIRM(0),

    /**
     * 1: 修改评级
     */
    MODIFY_GRADE(1),

    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static KpiUserCommentReviewTypeEnum getEnum(Integer type) {
        KpiUserCommentReviewTypeEnum[] enums = KpiUserCommentReviewTypeEnum.values();
        for (KpiUserCommentReviewTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
