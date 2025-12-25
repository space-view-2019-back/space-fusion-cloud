package com.sf.quality.model.vo.stat;

import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import lombok.Data;

@Data
public class QualityConfirmModelImplementationStatOriginDataVO {

    /**
     * 流程策划ID
     */
    private Long processPlanDefinitionId;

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
     * 是否开启流程
     */
    private Boolean whetherStartProcess;

    /**
     * 流程id
     */
    private Long waveProcessId;

    /**
     * 目标表单主表数据主键id
     */
    private Long targetFormDataMainId;

    /**
     * 流程计划执行节点状态
     */
    private ProcessPlanExecutionNodeStatusEnum planExecutionNodeStatus;

    /**
     * 流程策划节点ID
     */
    private Long processPlanNodeId;
}
