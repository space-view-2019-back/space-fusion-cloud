package com.sf.form.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务节点审批状态枚举
 * 用于流程审批中的节点状态定义
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum BusNodeApprovalStatusEnum {
    
    /**
     * 已通过
     */
    APPROVED("APPROVED", "已通过"),
    
    /**
     * 已拒绝
     */
    REJECTED("REJECTED", "已拒绝"),
    
    /**
     * 进行中（待处理）
     */
    PENDING("PENDING", "进行中（待处理）"),
    
    /**
     * 已回退
     */
    ROLLBACK("ROLLBACK", "已回退"),
    
    /**
     * 已取消
     */
    CANCELLED("CANCELLED", "已取消"),
    
    /**
     * 自动通过
     */
    AUTO_APPROVED("AUTO_APPROVED", "自动通过"),
    
    /**
     * 自动拒绝
     */
    AUTO_REJECTED("AUTO_REJECTED", "自动拒绝"),
    
    /**
     * 自动回退
     */
    AUTO_ROLLBACK("AUTO_ROLLBACK", "自动回退");
    
    @JsonValue
    private final String status;
    private final String description;
    
    /**
     * 根据状态码获取枚举
     * 
     * @param status 状态码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果状态码不存在
     */
    @JsonCreator
    public static BusNodeApprovalStatusEnum fromStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException("审批状态码不能为空");
        }
        
        for (BusNodeApprovalStatusEnum statusEnum : values()) {
            if (statusEnum.status.equals(status)) {
                return statusEnum;
            }
        }
        
        throw new IllegalArgumentException("不支持的审批状态: " + status);
    }
    
    /**
     * 检查状态码是否有效
     * 
     * @param status 状态码
     * @return 是否有效
     */
    public static boolean isValidStatus(String status) {
        if (status == null) {
            return false;
        }
        
        for (BusNodeApprovalStatusEnum statusEnum : values()) {
            if (statusEnum.status.equals(status)) {
                return true;
            }
        }
        
        return false;
    }
}
