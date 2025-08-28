package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReportPermissionTypeEnum {

    /**
     * 私有
     */
    PRIVATE(1),
    /**
     * 公开
     */
    PUBLIC(2),
    /**
     * 指定组
     */
    ASSIGN_ROLE(3),
    /**
     * 指定人
     */
    ASSIGN_USER(4),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    @JsonCreator
    public static ReportPermissionTypeEnum getEnum(Integer type) {
        ReportPermissionTypeEnum[] enums = ReportPermissionTypeEnum.values();
        for (ReportPermissionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
