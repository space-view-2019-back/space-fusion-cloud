package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum OperateType {
    ADD(1, "添加"),
    UPDATE(2, "修改"),
    DELETE(3, "删除"),
    DISABLE(4, "禁用"),
    ENABLE(5, "启用"),
    CANCEL(6, "撤销"),
    TRANSMIT(7, "审批转交"),
    VERIFY(8, "校验"),
    APPLY(9, "审核"),
    ;


    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static OperateType getEnum(Integer type) {
        OperateType[] enums = OperateType.values();
        for (OperateType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
