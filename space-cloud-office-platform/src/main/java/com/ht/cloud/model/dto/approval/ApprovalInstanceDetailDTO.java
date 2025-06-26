package com.ht.cloud.model.dto.approval;

import lombok.Data;

import java.util.List;

/**
 * 钉钉审批实例详情DTO
 * 用于封装从 "obtains-the-details-of-a-single-approval-instance-pop" API 返回的完整数据结构。
 */
@Data
public class ApprovalInstanceDetailDTO {

    /**
     * 审批实例关联的附议流程实例列表
     * 示例: []
     */
    private List<String> attachedProcessInstanceIds;

    /**
     * 审批操作类型
     * 枚举值：
     * - NONE: 未执行任何操作
     * - MODIFY: 修改表单
     * - REVOKE: 撤销
     * - NONE_FINISH: 无需处理，直接通过
     * 示例: "NONE"
     */
    private String bizAction;

    /**
     * 业务数据，为表单中配置了"bizAlias"的组件的"value"的JSON序列化字符串。
     * 示例: "{}"
     */
    private String bizData;

    /**
     * 业务唯一ID (businessId)，通常用于唯一标识业务数据。
     * 示例: "202506241114000144784"
     */
    private String businessId;

    /**
     * 审批实例创建时间，格式为 ISO 8601。
     * 示例: "2025-06-24T11:14Z"
     */
    private String createTime;

    /**
     * 表单组件值列表，包含审批单中所有组件的当前值。
     */
    private List<ApprovalFormComponentValueDTO> formComponentValues;

    /**
     * 操作记录列表，记录了审批流程中的每一步操作。
     */
    private List<ApprovalOperationRecordDTO> operationRecords;

    /**
     * 发起人所属部门的ID。
     * 示例: "94049587"
     */
    private String originatorDeptId;

    /**
     * 发起人所属部门的名称。
     * 示例: "三部-三部3室"
     */
    private String originatorDeptName;

    /**
     * 发起人的用户ID (userid)。
     * 示例: "676864132333294625"
     */
    private String originatorUserId;

    /**
     * 审批结果。
     * 枚举值：
     * - agree: 同意
     * - refuse: 拒绝
     * 示例: "agree"
     */
    private String result;

    /**
     * 审批实例状态。
     * 枚举值：
     * - RUNNING: 审批中
     * - TERMINATED: 已终止
     * - COMPLETED: 已完成
     * - CANCELED: 已取消
     * 示例: "RUNNING"
     */
    private String status;

    /**
     * 审批任务列表，包含了当前待处理和已处理的任务信息。
     */
    private List<ApprovalTaskDTO> tasks;

    /**
     * 审批实例的标题。
     * 示例: "蒙利发提交的内部培训记录及效果评估表"
     */
    private String title;

}
