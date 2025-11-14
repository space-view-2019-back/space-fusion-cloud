package com.sf.quality.model.vo;

import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程策划执行分页列表视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class BWaveProcessPlanExecutionPageVO extends BWaveProcessPlanExecution {

}

