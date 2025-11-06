package com.sf.quality.model.vo;

import com.sf.quality.model.entity.BWaveProcessPlanNode;
import com.sf.quality.model.enums.ProcessPlanNodeApprovalStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划执行节点审批详情视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanExecutionNodeApprovalDetailVO extends BWaveProcessPlanNode {

    /**
     * 节点审批状态
     */
    private ProcessPlanNodeApprovalStatusEnum approvalStatus;

    /**
     * 节点关联流程列表
     */
    private List<ProcessPlanExecutionNodeJoinApprovalDetailVO> processPlanNodeJoinList;
}

