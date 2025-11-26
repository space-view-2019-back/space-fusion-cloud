package com.sf.quality.model.vo;

import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.quality.model.entity.RWaveProcessPlanNodeJoin;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程策划执行节点关联流程审批详情视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanExecutionNodeJoinApprovalDetailVO extends RWaveProcessPlanNodeJoin {

    /**
     * 关联的流程实例ID，关联到 b_wave_process 表的 id，对应基于该表单发起的实际流程实例
     */
    private Long waveProcessId;

    /**
     * 流程是否已完成（true表示已完成，false表示未完成）
     */
    private Boolean processCompleted;

    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;
}

