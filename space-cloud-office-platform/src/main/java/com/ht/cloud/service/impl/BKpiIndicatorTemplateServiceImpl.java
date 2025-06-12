package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.kpi.KpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.dao.mapper.BKpiIndicatorTemplateMapper;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 指标模板表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class BKpiIndicatorTemplateServiceImpl extends ServiceImpl<BKpiIndicatorTemplateMapper, BKpiIndicatorTemplate> implements IBKpiIndicatorTemplateService {

    @Autowired
    private IRKpiIndicatorTemplatesWeightService kpiIndicatorTemplatesWeightService;


    @Override
    public void saveTemplate(KpiIndicatorTemplateDTO kpiIndicatorDTO, List<Long> removesCategoryIds, List<Long> removesIndicatorIds) {
        if (CollectionUtil.isNotEmpty(removesCategoryIds)) {
            removesIndicatorIds.addAll(removesCategoryIds);
        }
        if (CollectionUtil.isNotEmpty(removesIndicatorIds)) {
            kpiIndicatorTemplatesWeightService.lambdaUpdate().in(RKpiIndicatorTemplatesWeight::getId, removesIndicatorIds).remove();
        }
        BKpiIndicatorTemplate kpiIndicatorTemplate = kpiIndicatorDTO.transEntity();
        saveOrUpdate(kpiIndicatorTemplate);

        List<RKpiIndicatorTemplatesWeight> kpiIndicatorTemplatesWeights = kpiIndicatorDTO.transWeightList();
        kpiIndicatorTemplatesWeightService.saveOrUpdateBatch(kpiIndicatorTemplatesWeights);
    }
}
