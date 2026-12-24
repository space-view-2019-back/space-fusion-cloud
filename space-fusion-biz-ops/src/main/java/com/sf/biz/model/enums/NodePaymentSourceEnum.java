package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节点付款单来源
 * <p>
 * 付款侧统一付款单据，两个入口共用同一张表 {@code b_appropriation_request}，结果一致
 * （已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>{@code MARKET}：登记即已确认（原「合同经费拨款请示」入口），登记后节点随即完成</li>
 *     <li>{@code LEADER_REQUEST}：负责人发起付款并上传付款凭证，需管理人员确认付款</li>
 * </ul>
 *
 * @since 2026-12-21
 */
@Getter
@AllArgsConstructor
public enum NodePaymentSourceEnum {

    /**
     * 登记即已确认（合同经费拨款请示入口）
     */
    MARKET("MARKET", "登记即已确认"),

    /**
     * 负责人发起付款，需管理人员确认
     */
    LEADER_REQUEST("LEADER_REQUEST", "负责人发起付款"),

    ;

    /**
     * 存储在数据库中的值
     */
    @JsonValue
    @EnumValue
    private final String value;

    /**
     * 中文描述
     */
    private final String desc;

    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static NodePaymentSourceEnum fromValue(String value) {
        for (NodePaymentSourceEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
