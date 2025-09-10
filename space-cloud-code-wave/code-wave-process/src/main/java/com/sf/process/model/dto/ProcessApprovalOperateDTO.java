package com.sf.process.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * 流程审批操作DTO
 * 用于处理审批、拒绝、撤销、回退等操作
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalOperateDTO {

    /**
     * 审批记录ID（必填）
     */
    @NotNull(message = "审批记录ID不能为空")
    private Long approvalRecordId;

    /**
     * 流程实例ID（必填）
     */
    @NotEmpty(message = "流程实例ID不能为空")
    private String processInstanceId;

    /**
     * 任务ID（审批、拒绝时必填）
     */
    private String taskId;

    /**
     * 操作类型（必填）
     * APPROVE: 同意
     * REJECT: 拒绝
     * CANCEL: 撤销
     * ROLLBACK: 回退
     * SUSPEND: 暂停
     * RESUME: 恢复
     * TERMINATE: 终止
     */
    @NotEmpty(message = "操作类型不能为空")
    private String operationType;

    /**
     * 操作意见或理由（必填）
     */
    @NotEmpty(message = "操作意见不能为空")
    private String comment;

    /**
     * 下一步审批人ID列表（同意时可选）
     * 如果不指定，系统会根据流程定义自动分配
     */
    private List<Long> nextApproverIds;

    /**
     * 回退目标节点（回退操作时必填）
     */
    private String rollbackTargetNodeId;

    /**
     * 抄送人员ID列表（可选）
     */
    private List<Long> ccUserIds;

    /**
     * 自定义变量（可选）
     * 用于流程中的条件判断或数据传递
     */
    private Map<String, Object> processVariables;

    /**
     * 附件列表（可选）
     */
    private List<String> attachments;

    /**
     * 操作优先级（可选）
     * 1-普通，2-重要，3-紧急
     */
    private Integer priority = 1;

    /**
     * 是否发送通知（可选，默认true）
     */
    private Boolean sendNotification = true;

    /**
     * 通知方式（可选）
     * EMAIL: 邮件
     * DINGTALK: 钉钉
     * SMS: 短信
     * SYSTEM: 系统内通知
     */
    private List<String> notificationTypes;

    /**
     * 操作扩展参数（可选）
     */
    private Map<String, Object> extParams;
} 