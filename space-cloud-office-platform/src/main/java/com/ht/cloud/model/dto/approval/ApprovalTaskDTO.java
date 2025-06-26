package com.ht.cloud.model.dto.approval;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor

/**
 * 审批任务DTO
 * 代表一个具体的审批待办或已办任务。
 */
public class ApprovalTaskDTO {

    /**
     * 任务节点ID。
     * 示例: "ff63_2a9f"
     */
    private String activityId;

    /**
     * 任务创建时间，格式为 ISO 8601。
     * 示例: "2025-06-24T11:14Z"
     */
    private String createTime;

    /**
     * 任务完成时间，格式为 ISO 8601。如果任务未完成，此字段可能不存在或为null。
     * 示例: "2025-06-24T11:18Z"
     */
    private String finishTime;

    /**
     * 移动端审批任务URL。
     * 示例: "aflow.dingtalk.com?procInsId=..."
     */
    private String mobileUrl;

    /**
     * PC端审批任务URL。
     * 示例: "aflow.dingtalk.com?procInsId=..."
     */
    private String pcUrl;

    /**
     * 任务处理结果。
     * 枚举值：
     * - AGREE: 同意
     * - REFUSE: 拒绝
     * - REDIRECTED: 已转交
     * - CANCELED: 已取消
     * - NONE: 未处理
     * 示例: "REDIRECTED"
     */
    private String result;

    /**
     * 任务状态。
     * 枚举值：
     * - RUNNING: 进行中
     * - COMPLETED: 已完成
     * - CANCELED: 已取消
     * 示例: "CANCELED"
     */
    private String status;

    /**
     * 任务的唯一ID。
     * 示例: "94471743048"
     */
    private String taskId;

    /**
     * 任务处理人的用户ID (userid)。
     * 示例: "232831141526625162"
     */
    private String userId;

    // Getter and Setter methods...
}

