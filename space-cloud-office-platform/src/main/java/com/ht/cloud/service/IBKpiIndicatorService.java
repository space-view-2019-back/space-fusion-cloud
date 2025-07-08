package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiIndicatorDTO;
import com.ht.cloud.model.dto.kpi.KpiIndicatorStatusDTO;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorDTO;
import jakarta.validation.Valid;

import java.util.Map;

/**
 * <p>
 * 指标信息表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IBKpiIndicatorService extends IService<BKpiIndicator> {

    /**
     * 添加KPI考核指标
     *
     * @param kpiIndicatorDTO KPI指标数据传输对象
     */
    void saveKpiIndicator(KpiIndicatorDTO kpiIndicatorDTO);

    boolean changeIndicatorStatus(KpiIndicatorStatusDTO statusDTO);

    Page<BKpiIndicator> listPage(QueryKpiIndicatorDTO queryDto);

    Map<String, Long> dataMap();
}
