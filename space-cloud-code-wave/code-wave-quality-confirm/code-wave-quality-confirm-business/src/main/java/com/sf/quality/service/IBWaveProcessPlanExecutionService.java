package com.sf.quality.service;

import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 流程策划执行实例表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
public interface IBWaveProcessPlanExecutionService extends IService<BWaveProcessPlanExecution> {

    CommonResponse<?> planExecute(WaveProcessPlanExecuteDTO dto);

    CommonResponse<?> startPlanNodeFormExecute(WaveStartPlanNodeFormExecuteDTO dto);
}
