package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目合同类型枚举
 * <p>
 * 固定两类：项目收款合同、项目付款合同。
 * 合同类型在创建合同时确定，并决定合同创建时维护收款节点还是付款节点：
 * 项目收款合同维护收款节点，项目付款合同维护付款节点。
 */
@Getter
@AllArgsConstructor
public enum ContractNatureEnum {

    /**
     * 项目收款合同（创建时维护收款节点）
     */
    RECEIVABLE("RECEIVABLE"),

    /**
     * 项目付款合同（创建时维护付款节点）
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
