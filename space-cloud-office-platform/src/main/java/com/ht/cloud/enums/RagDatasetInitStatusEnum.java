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
public enum RagDatasetInitStatusEnum {


    /**
     * 未初始化
     */
    UN_INIT(0, "未初始化"),

    /**
     * 初始化完成
     */
    INIT_COMPLETE(1, "初始化完成");


    @EnumValue
    @JsonValue
    private final Integer status;   // 类型

    private final String desc;   // 描述


    @JsonCreator
    public static RagDatasetInitStatusEnum getEnum(Integer status) {
        RagDatasetInitStatusEnum[] enums = RagDatasetInitStatusEnum.values();
        for (RagDatasetInitStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
