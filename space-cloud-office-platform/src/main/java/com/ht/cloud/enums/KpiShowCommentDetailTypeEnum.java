package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiShowCommentDetailTypeEnum {

    /**
     * 0 - 没有详情
     */
    NO_DETAIL(0, "没有详情"),


    /**
     * 1 - 有详情
     */
    HAS_DETAIL(1, "有详情"),

    ;


    @EnumValue
    @JsonValue
    private final Integer type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static KpiShowCommentDetailTypeEnum getEnum(Integer type) {
        KpiShowCommentDetailTypeEnum[] enums = KpiShowCommentDetailTypeEnum.values();
        for (KpiShowCommentDetailTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
