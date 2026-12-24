package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同节点状态枚举
 */
@Getter
@AllArgsConstructor
public enum ContractNodeStatusEnum {

    /**
     * 未完成
     */
    INCOMPLETE("INCOMPLETE"),

    /**
     * 部分收款（款已到账但未足额，足额即置为已结清）
     */
    ADVANCE_RECEIVED("ADVANCE_RECEIVED"),

    /**
     * 已结清
     */
    SETTLED("SETTLED"),

    /**
     * 待收回
     */
    PENDING_RECEIVABLE("PENDING_RECEIVABLE"),

    /**
     * 待开票
     */
    PENDING_INVOICE("PENDING_INVOICE"),

    /**
     * 待开票、部分收款
     */
    PENDING_INVOICE_ADVANCE_RECEIVED("PENDING_INVOICE_ADVANCE_RECEIVED"),

    /**
     * 部分付款（款已支付但未足额，足额即置为已结清）
     */
    ADVANCE_PAYMENT("ADVANCE_PAYMENT"),

    /**
     * 待付款
     */
    PENDING_PAYMENT("PENDING_PAYMENT"),

    /**
     * 待收票
     */
    PENDING_RECEIPT("PENDING_RECEIPT"),

    /**
     * 待收票、部分付款
     */
    PENDING_RECEIPT_ADVANCE_PAYMENT("PENDING_RECEIPT_ADVANCE_PAYMENT");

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
     * @return 对应的 ContractNodeStatus 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static ContractNodeStatusEnum fromValue(String value) {
        for (ContractNodeStatusEnum status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }
        return null;
    }

}
