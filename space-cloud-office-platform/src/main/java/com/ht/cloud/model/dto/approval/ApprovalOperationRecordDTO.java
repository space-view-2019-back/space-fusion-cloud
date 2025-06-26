package com.ht.cloud.model.dto.approval;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
/**
 * 审批操作记录DTO
 * 记录了审批流程中的一个操作，如发起、同意、转交等。
 */
public class ApprovalOperationRecordDTO {

    /**
     * 操作发生的日期时间，格式为 ISO 8601。
     * 示例: "2025-06-24T11:14Z"
     */
    private String date;

    /**
     * 操作时填写的备注/评论。
     * 示例: ""
     */
    private String remark;

    /**
     * 操作结果。
     * 枚举值：
     * - AGREE: 同意
     * - REFUSE: 拒绝
     * - REDIRECTED: 转交
     * - NONE: 无需处理
     * 示例: "AGREE"
     */
    private String result;

    /**
     * 操作类型。
     * 枚举值：
     * - START_PROCESS_INSTANCE: 发起流程
     * - EXECUTE_TASK_NORMAL: 正常处理任务
     * - REDIRECT_TASK: 转交任务
     * - ...
     * 示例: "START_PROCESS_INSTANCE"
     */
    private String type;

    /**
     * 执行此操作的用户ID (userid)。
     * 示例: "676864132333294625"
     */
    private String userId;

    // Getter and Setter methods...
}

