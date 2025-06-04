package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 */
@Getter
@AllArgsConstructor
public enum RagDatasetFileTypeEnum {


    /**
     * 默认
     */
    DEFAULT(0, "默认"),

    /**
     * 用户上传
     */
    USER(1, "用户上传");


    @EnumValue
    @JsonValue
    private final Integer type;   // 类型

    private final String desc;   // 描述


    @JsonCreator
    public static RagDatasetFileTypeEnum getEnum(Integer type) {
        RagDatasetFileTypeEnum[] enums = RagDatasetFileTypeEnum.values();
        for (RagDatasetFileTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
