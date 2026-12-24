package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节点收款单来源
 * <p>
 * 收款侧统一收款单据，两个入口共用同一张表，结果一致（已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>{@code MARKET}：市场部直接登记（原「到款通知单」入口），登记即已确认</li>
 *     <li>{@code LEADER_REQUEST}：负责人发起请款并上传请款凭证，需市场部确认收款</li>
 * </ul>
 */
@Getter
@AllArgsConstructor
public enum NodeReceiptSourceEnum {

    /**
     * 市场部直接登记（到款通知单入口）
     */
    MARKET("MARKET", "市场部直接登记"),

    /**
     * 负责人发起请款，需市场部确认收款
     */
    LEADER_REQUEST("LEADER_REQUEST", "负责人请款"),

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
    public static NodeReceiptSourceEnum fromValue(String value) {
        for (NodeReceiptSourceEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
