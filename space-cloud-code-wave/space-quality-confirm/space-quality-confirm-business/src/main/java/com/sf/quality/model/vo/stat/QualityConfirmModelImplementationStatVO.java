package com.sf.quality.model.vo.stat;

import com.sf.quality.model.enums.ProcessPlanNodeApprovalStatusEnum;
import lombok.Data;

@Data
public class QualityConfirmModelImplementationStatVO {

    /**
     * 流程策划ID
     */
    private Long processPlanId;

    /**
     * 流程策划名称
     */
    private String processPlanName;

    /**
     * 流程策划实例ID
     */
    private Long processPlanExecutionId;
    /**
     * 执行标题
     */
    private String executionTitle;

    /**
     * 表单数量（采集中）
     */
    private Long collectingFormCount;

    /**
     * 表单数量（已完成）
     */
    private Long completedFormCount;

    /**
     * 表单总数
     */
    private Long totalFormCount;

    /**
     * 执行实例审批状态：0-未审批完，1-已审批完
     */
    private ProcessPlanNodeApprovalStatusEnum approvalStatus;

    /**
     * 节点总数
     */
    private Long totalNodeCount;

    /**
     * 已完成的节点数
     */
    private Long completedNodeCount;
}
