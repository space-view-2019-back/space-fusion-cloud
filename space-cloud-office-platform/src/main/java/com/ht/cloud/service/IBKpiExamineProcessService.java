package com.ht.cloud.service;

import com.ht.cloud.model.dto.kpi.KpiExamPlanProcessDTO;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 考核计划流程 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IBKpiExamineProcessService extends IService<BKpiExamineProcess> {

    void saveData(@Valid KpiExamPlanProcessDTO kpiExamPlanProcessDTO, List<Long> removeIds);
}
