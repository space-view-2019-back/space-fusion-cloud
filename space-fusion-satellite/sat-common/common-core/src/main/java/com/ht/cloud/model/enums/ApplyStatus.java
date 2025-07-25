package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ApplyStatus {

    UN_COMMIT(-1, "待提交", 0),
    VERIFY(1, "校验中", 0),
    VERIFY_FAIL(2, "校验失败", 1),
    APPLY(3, "审核中", 1),
    APPLY_FAIL(4, "审核失败", 3),
    APPLY_SUCCESS(5, "审核通过", 3),
    CANCEL(6, "取消", 0),
    ;

    @EnumValue
    @JsonValue
    private Integer status;

    private String desc;

    private Integer beforeStatus;

    @JsonCreator
    public static ApplyStatus getEnum(Integer status) {
        ApplyStatus[] enums = ApplyStatus.values();
        for (ApplyStatus temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    public Boolean unEdit() {
        return VERIFY.equals(this) || APPLY.equals(this);
    }

    public OperateType getOperateType() {
        if (VERIFY.equals(this)
                || VERIFY_FAIL.equals(this)) {
            return OperateType.VERIFY;
        }
        return OperateType.APPLY;
    }

}
