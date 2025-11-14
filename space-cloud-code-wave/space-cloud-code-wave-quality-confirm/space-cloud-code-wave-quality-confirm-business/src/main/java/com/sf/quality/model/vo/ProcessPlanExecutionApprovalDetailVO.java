package com.sf.quality.model.vo;

import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划执行审批详情视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanExecutionApprovalDetailVO extends BWaveProcessPlanVersion {

    /**
     * 流程策划节点列表
     */
    private List<ProcessPlanExecutionNodeApprovalDetailVO> processPlanNodeList;
}

