package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同节点变更审批来源
 * <p>
 * 本期未接入任何审批流（钉钉抓取模式与 OA 通用流程均未落地），统一记录 {@link #NONE}。
 * 后续接入审批时仅需追加对应来源值，变更记录表结构不变。
 */
@Getter
@AllArgsConstructor
public enum NodeChangeProcessSourceEnum {

    /**
     * 无审批流程：变更直接生效
     */
    NONE("NONE", "无审批流程"),

    /**
     * OA 通用审批流程（预留）
     */
    OA("OA", "OA通用审批"),

    ;

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final String value;

    private final String desc;

    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static NodeChangeProcessSourceEnum fromValue(String value) {
        for (NodeChangeProcessSourceEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
