package com.ht.cloud.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RagFileAccessApplyStatusEnum {
    /**
     * 待审批
     */
    APPROVE_ING(0, "审批中"),
    /**
     * 审批通过
     */
    APPROVE_PASS(1, "审批通过"),
    /**
     * 审批拒绝
     */
    APPROVE_REJECT(2, "审批拒绝"),

    /**
     * 撤销
     */
    CANCEL(3, "撤销")
    ;


    @EnumValue
    @JsonValue
    private final Integer type;   // 类型

    private final String desc;   // 描述

    /**
     * 根据code获取枚举值
     *
     * @param code code值
     * @return 枚举值，如果不存在返回null
     */
    public static RagFileAccessApplyStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (RagFileAccessApplyStatusEnum value : values()) {
            if (value.getType().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
