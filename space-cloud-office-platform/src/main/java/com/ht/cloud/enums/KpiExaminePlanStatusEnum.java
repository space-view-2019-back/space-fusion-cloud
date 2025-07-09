package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiExaminePlanStatusEnum {

    /**
     * 0: 未发布
     */
    UNPUBLISHED(0),


    /**
     * 1: 已发布
     */
    PUBLISHED(1),


    /**
     * 2: 已撤回
     */
    WITHDRAWN(2),

    /**
     * 3: 发布中
     */
    RELEASING(3),

    /**
     * 4: 发布失败
     */
    RELEASE_FAILED(4),

    /**
     * 5: 已归档
     */
    ARCHIVE(5),
    ;

    @EnumValue
    @JsonValue
    private final Integer status;   // 模板类型


    @JsonCreator
    public static KpiExaminePlanStatusEnum getEnum(Integer status) {
        KpiExaminePlanStatusEnum[] enums = KpiExaminePlanStatusEnum.values();
        for (KpiExaminePlanStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
