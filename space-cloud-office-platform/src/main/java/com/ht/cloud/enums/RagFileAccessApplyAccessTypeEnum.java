package com.ht.cloud.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RagFileAccessApplyAccessTypeEnum {
    /**
     * 下载
     */
    DOWNLOAD(0, "下载"),
    ;


    @EnumValue
    @JsonValue
    private final Integer type;   // 类型

    private final String desc;   // 描述
}
