package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发票种类枚举
 * <p>
 * 固定四类：服务业、建筑业、增值税专用发票、增值税普通发票。
 */
@Getter
@AllArgsConstructor
public enum InvoiceTypeEnum {

    /**
     * 服务业
     */
    SERVICE("SERVICE", "服务业"),

    /**
     * 建筑业
     */
    CONSTRUCTION("CONSTRUCTION", "建筑业"),

    /**
     * 增值税专用发票
     */
    VAT_SPECIAL("VAT_SPECIAL", "增值税专用发票"),

    /**
     * 增值税普通发票
     */
    VAT_ORDINARY("VAT_ORDINARY", "增值税普通发票");

    /**
     * 存储在数据库中的值
     */
    @JsonValue
    @EnumValue
    private final String value;

    /**
     * 发票种类描述
     */
    private final String desc;

    /**
     * 根据数据库中的值查找对应的枚举实例
     *
     * @param value 数据库存储的值
     * @return 对应的枚举实例，找不到返回 null
     */
    @JsonCreator
    public static InvoiceTypeEnum fromValue(String value) {
        for (InvoiceTypeEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
