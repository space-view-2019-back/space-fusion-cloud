package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 试题类型枚举
 */
@Getter
@AllArgsConstructor
public enum RagDatasetViewTypeEnum {
    /**
     * 0 - 默认权限
     */
    DEFAULT(0, "默认权限"),

    /**
     * 1 - 所有人都能查看
     */
    ALL(1, "所有人都能查看");


    @EnumValue
    @JsonValue
    private final Integer code;
    
    private final String desc;

    @JsonCreator
    public static RagDatasetViewTypeEnum getEnum(Integer code) {
        RagDatasetViewTypeEnum[] enums = RagDatasetViewTypeEnum.values();
        for (RagDatasetViewTypeEnum anEnum : enums) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }
}
