package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiShowCommentDataTypeSourceEnum {

    /**
     * 0 - 正常业务数据
     */
    NORMAL("NORMAL", "正常业务数据"),


    /**
     * 1 - 人事导入的数据
     */
    IMPORT("IMPORT", "人事导入的数据"),

    ;


    @EnumValue
    @JsonValue
    private final String type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static KpiShowCommentDataTypeSourceEnum getEnum(Integer type) {
        KpiShowCommentDataTypeSourceEnum[] enums = KpiShowCommentDataTypeSourceEnum.values();
        for (KpiShowCommentDataTypeSourceEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
