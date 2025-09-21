package com.ht.cloud.service;

import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeDTO;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 考核计划范围 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IBKpiExamineRangeService extends IService<BKpiExamineRange> {

    void saveData(@Valid KpiExamPlanRangeDTO kpiExamPlanRangeDTOS,  List<Long> removeIds);

}
