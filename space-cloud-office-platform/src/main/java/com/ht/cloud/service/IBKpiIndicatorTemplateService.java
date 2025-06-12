package com.ht.cloud.service;

import com.ht.cloud.model.dto.kpi.KpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 指标模板表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IBKpiIndicatorTemplateService extends IService<BKpiIndicatorTemplate> {

    void saveTemplate(@Valid KpiIndicatorTemplateDTO kpiIndicatorDTO, List<Long> removesCategoryIds, List<Long> removesIndicatorIds);
}
