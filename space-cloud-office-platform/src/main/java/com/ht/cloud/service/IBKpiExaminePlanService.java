package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiExamPlanEditDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.Map;

/**
 * <p>
 * 考核计划表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IBKpiExaminePlanService extends IService<BKpiExaminePlan> {

    Page<KpiExaminePlanPageVo> listPage(QueryKpiExaminePlanDTO dto);

    CommonResponse<?> revoke(Long id);

    CommonResponse<?> archive(Long id);

    CommonResponse<?> copyPlan(Long id);

    Map<String, Long> dataMap();

    CommonResponse<?> deleteData(Long id);

    CommonResponse<?> planEdit(KpiExamPlanEditDTO dto);
}
