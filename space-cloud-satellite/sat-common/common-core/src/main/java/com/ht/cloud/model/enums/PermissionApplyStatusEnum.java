package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum PermissionApplyStatusEnum {

    APPLY(0, "审批中"),
    PORTION_APPROVE(1, "部分同意"),
    APPROVE(2, "同意"),
    REJECT(3, "拒绝"),
    CANCEL(4, "撤销");

    @Setter
    @EnumValue
    private Integer status;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static PermissionApplyStatusEnum getEnum(Integer status) {
        PermissionApplyStatusEnum[] enums = PermissionApplyStatusEnum.values();
        for (PermissionApplyStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getStatus() {
        return status;
    }

}
