package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节点付款单确认状态
 * <p>
 * 付款走「发起 → 确认」两步：发起生成待确认付款单，确认成功后回写节点累计已付款金额、
 * 实际完成时间与确认人，并在确认金额足额节点含税金额时将节点置为完成状态（已结清），未足额则保持待收 / 待付等中间态。
 * </p>
 *
 * @since 2026-12-21
 */
@Getter
@AllArgsConstructor
public enum NodePaymentConfirmStatusEnum {

    /**
     * 待确认：已发起付款，等待确认
     */
    PENDING_CONFIRM("PENDING_CONFIRM", "待确认"),

    /**
     * 已确认：确认付款完成
     */
    CONFIRMED("CONFIRMED", "已确认"),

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
    public static NodePaymentConfirmStatusEnum fromValue(String value) {
        for (NodePaymentConfirmStatusEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
