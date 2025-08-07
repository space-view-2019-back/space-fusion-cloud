package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SocketFormatEnums {

    /**
     * 心跳
     */
    HEART("heart"),


    /**
     * 数据体
     */
    DATA("data"),

    /**
     * 结束提示
     */
    END("end"),


    /**
     * 异常提示
     */
    ERROR("error"),

    /**
     * 强制关闭
     */
    CLOSE("close"),
    ;


    @EnumValue
    @JsonValue
    private final String type;   // 模板类型


    @JsonCreator
    public static SocketFormatEnums getEnum(String type) {
        SocketFormatEnums[] enums = SocketFormatEnums.values();
        for (SocketFormatEnums temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
