package com.sf.form.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 节点审批状态枚举
 *
 * @author system
 * @since 2025-01-16
 */
public enum NodeApprovalRecordStatusEnum {
    PENDING("PENDING", "待审批"),
    APPROVED("APPROVED", "已同意"),
    REJECTED("REJECTED", "已拒绝"),
    SKIPPED("SKIPPED", "已跳过");

    @EnumValue
    @JsonValue
    private final String status;
    private final String desc;
    
    NodeApprovalRecordStatusEnum(String status, String desc) {
        this.status = status;
        this.desc = desc;
    }
    
    public String getStatus() {
        return status;
    }
    
    public String getDesc() {
        return desc;
    }
}
