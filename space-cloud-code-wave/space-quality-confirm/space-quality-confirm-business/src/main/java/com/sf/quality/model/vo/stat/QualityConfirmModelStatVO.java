package com.sf.quality.model.vo.stat;

import lombok.Data;

@Data
public class QualityConfirmModelStatVO {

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
}
