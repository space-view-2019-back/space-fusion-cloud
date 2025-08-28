package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AisSourceEnum {

    DEPT_23(1, "23所"),
    TM_DATA(2, "TM数传"),
    DFH_FTP(3, "DFH文件扫描"),
    DATA_FIX(4, "数据补录"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AisSourceEnum getEnum(Integer type) {
        AisSourceEnum[] enums = AisSourceEnum.values();
        for (AisSourceEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
