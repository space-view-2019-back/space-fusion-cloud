package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiQueryUserDetailTypeEnum {


    /**
     * 1 - 评分
     */
    SCORE(1, "评分"),



    /**
     * 2 - 统计明细
     */
    STATISTICS_DETAIL(2, "统计明细"),



    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static KpiQueryUserDetailTypeEnum getEnum(Integer status) {
        KpiQueryUserDetailTypeEnum[] enums = KpiQueryUserDetailTypeEnum.values();
        for (KpiQueryUserDetailTypeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
