package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExamProcessNodeEnum {

    /**
     * 自评
     */
    SELF_EVALUATION(0),

    /**
     * 上级评价
     */
    SUPERVISOR_EVALUATION(1),

    /**
     * 部门负责人
     */
    DEPARTMENT_HEAD(2);


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码


    @JsonCreator
    public static ExamProcessNodeEnum getEnum(Integer status) {
        ExamProcessNodeEnum[] enums = ExamProcessNodeEnum.values();
        for (ExamProcessNodeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
