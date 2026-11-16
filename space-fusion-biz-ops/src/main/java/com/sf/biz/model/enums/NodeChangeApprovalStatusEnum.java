package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同节点变更审批状态
 * <p>
 * 本期审批流尚未接入，所有变更统一记录为 {@link #NOT_REQUIRED}（直接生效、未走审批）。
 * 后续接入审批后，可直接复用本枚举的 PENDING / APPROVED / REJECTED，无需调整表结构。
 */
@Getter
@AllArgsConstructor
public enum NodeChangeApprovalStatusEnum {

    /**
     * 无需审批：变更直接生效（本期默认）
     */
    NOT_REQUIRED("NOT_REQUIRED", "无需审批"),

    /**
     * 审批中（预留，审批接入后使用）
     */
    PENDING("PENDING", "审批中"),

    /**
     * 审批通过（预留，审批接入后使用）
     */
    APPROVED("APPROVED", "审批通过"),

    /**
     * 审批驳回（预留，审批接入后使用）
     */
    REJECTED("REJECTED", "审批驳回"),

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
    public static NodeChangeApprovalStatusEnum fromValue(String value) {
        for (NodeChangeApprovalStatusEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
