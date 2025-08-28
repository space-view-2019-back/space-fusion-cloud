package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@AllArgsConstructor
public enum SyncTypeEnum {

    SATELLITE(1),// 卫星下所有所有遥测【包】+【参数】同步
    PACKAGE(2),// 只同步单个遥测包
    PACKAGE_PARAM(3),// 同步单个遥测【包】+【包下参数】
    PARAM(4);// 只同步多个遥测参数

    @Setter
    @EnumValue
    private Integer type;

    @JsonCreator
    public static SyncTypeEnum getEnumByType(Integer type) {
        SyncTypeEnum[] enums = values();
        for (SyncTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }
}
