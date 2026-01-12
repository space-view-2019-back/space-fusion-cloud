package com.sf.quality.model.vo;

import com.sf.quality.model.entity.BWaveProcessPlanNodeJoinDefaultValue;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程策划节点关联默认值配置详情VO
 *
 * @author system
 * @since 2025-01-09
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanNodeJoinDefaultValueDetailVO extends BWaveProcessPlanNodeJoinDefaultValue {
}
