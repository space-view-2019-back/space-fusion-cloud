package com.sf.quality.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProcessPlanVersionStatus {

    /**
     * 0 - 草稿
     */
    DRAFT(0, "草稿"),

    /**
     * 1 - 审批中
     */
    APPROVING(1, "审批中"),

    /**
     * 2 - 已发布（审批通过）
     */
    PUBLISHED(2, "已发布"),

    /**
     * 3 - 审批失败
     */
    APPROVAL_FAILED(3, "审批失败");

    @EnumValue
    @JsonValue
    private final Integer status;

    private final String desc;

    @JsonCreator
    public static ProcessPlanVersionStatus getEnum(Integer status) {
        for (ProcessPlanVersionStatus value : ProcessPlanVersionStatus.values()) {
            if (value.getStatus().equals(status)) {
                return value;
            }
        }
        return null;
    }
}


