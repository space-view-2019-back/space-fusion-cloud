package com.sf.quality.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 流程策划节点审批状态枚举
 * 
 * @author system
 * @since 2025-01-15
 */
@Getter
@AllArgsConstructor
public enum ProcessPlanNodeApprovalStatusEnum {

    /**
     * 0未审批完
     */
    NOT_APPROVED(0, "未审批完"),

    /**
     * 1已审批完
     */
    COMPLETED(1, "已审批完");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String description;
}

