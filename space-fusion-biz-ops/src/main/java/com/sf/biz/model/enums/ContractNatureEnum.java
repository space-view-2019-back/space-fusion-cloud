package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同性质枚举
 */
@Getter
@AllArgsConstructor
public enum ContractNatureEnum {

    /**
     * 收款
     */
    RECEIVABLE("RECEIVABLE"),

    /**
     * 支出
     */
    EXPENDITURE("EXPENDITURE");

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final String value;


    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 ContractNature 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static ContractNatureEnum fromValue(String value) {
        for (ContractNatureEnum nature : values()) {
            if (nature.value.equals(value)) {
                return nature;
            }
        }
        return null;
    }

}
