package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同节点变更动作类型
 * <p>
 * 依据需求 V0.41 §4.5.1.4 / F-CTR-13：节点确认人对节点执行「确认完成」，
 * 或发起「节点调整」申请（收款走 F-CTR-10，付款走 F-CTR-11）。
 */
@Getter
@AllArgsConstructor
public enum ContractNodeChangeActionEnum {

    /**
     * 确认完成：仅登记实际完成时间等确认类信息，不涉及计划时间调整
     */
    CONFIRM("CONFIRM", "确认完成"),

    /**
     * 节点调整：调整计划时间、节点金额等节点信息
     */
    ADJUST("ADJUST", "节点调整"),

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
    public static ContractNodeChangeActionEnum fromValue(String value) {
        for (ContractNodeChangeActionEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
