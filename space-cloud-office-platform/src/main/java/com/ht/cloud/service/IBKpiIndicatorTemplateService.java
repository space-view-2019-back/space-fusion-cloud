package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiIndicatorTemplateDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatePageVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatesWeightVo;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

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

    Page<KpiIndicatorTemplatePageVo> listPage(QueryKpiIndicatorTemplateDTO queryDto);

    List<KpiIndicatorTemplatesWeightVo> makeVoTemplateData(List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightListIn, Map<Long, BLevelDict> categoryMap, Map<Long, BKpiIndicator> kpiIndicatorMap);

    Map<String, Long> dataMap();

    CommonResponse<?> deleteData(Long id);
}
