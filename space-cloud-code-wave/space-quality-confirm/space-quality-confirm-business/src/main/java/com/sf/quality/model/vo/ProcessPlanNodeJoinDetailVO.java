package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveProcessPlanNodeJoin;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划节点关联流程详情视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanNodeJoinDetailVO extends RWaveProcessPlanNodeJoin {

    /**
     * 默认值配置列表
     */
    private List<ProcessPlanNodeJoinDefaultValueDetailVO> defaultValueList;
}
