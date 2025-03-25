package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum StorageTypeEnum {

    /**
     * 0 - 本地存储
     * 表示存储类型为本地存储。
     */
    LOCAL(0),

    /**
     * 1 - OBS存储
     * 表示存储类型为对象存储（OBS）。
     */
    OBS(1);

    @EnumValue
    @JsonValue
    private final int type;   // 存储类型


    @JsonCreator
    public static StorageTypeEnum getEnum(int type) {
        StorageTypeEnum[] enums = StorageTypeEnum.values();
        for (StorageTypeEnum temp : enums) {
            if (temp.getType() == type) {
                return temp;
            }
        }
        return null;
    }

}
