package com.sf.form.service;

import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.processPlan.ProcessPlanSaveDTO;
import com.sf.form.model.entity.BWaveProcessPlanVersion;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 流程策划表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
public interface IBWaveProcessPlanVersionService extends IService<BWaveProcessPlanVersion> {

    CommonResponse<?> saveProcessPlan(ProcessPlanSaveDTO saveDTO);

    CommonResponse<?> updateProcessPlan(ProcessPlanSaveDTO updateDTO);
}
