package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiCommentSubmitTypeEnum {

    /**
     * 0: 提交
     */
    COMMIT(0),


    /**
     * 1: 试算
     */
    TEST_CALC(1),


    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static KpiCommentSubmitTypeEnum getEnum(Integer type) {
        KpiCommentSubmitTypeEnum[] enums = KpiCommentSubmitTypeEnum.values();
        for (KpiCommentSubmitTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
