package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiIndicatorTemplateDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.dao.mapper.BKpiIndicatorTemplateMapper;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatePageVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatesWeightVo;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    private BKpiIndicatorTemplateMapper kpiIndicatorTemplateMapper;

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

    @Override
    public Page<KpiIndicatorTemplatePageVo> listPage(QueryKpiIndicatorTemplateDTO queryDto) {
        Page<KpiIndicatorTemplatePageVo> kpiIndicatorTemplatePageVoPage = kpiIndicatorTemplateMapper.listPage(queryDto);
        List<KpiIndicatorTemplatePageVo> records = kpiIndicatorTemplatePageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return kpiIndicatorTemplatePageVoPage;
        }
        List<Long> templateIdList = records.stream().map(KpiIndicatorTemplatePageVo::getId).toList();
        List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().in(RKpiIndicatorTemplatesWeight::getTemplateId, templateIdList).list();
        // 按照模板id进行分组
        Map<Long, List<RKpiIndicatorTemplatesWeight>> indicatorTemplatesWeightMap = indicatorTemplatesWeightList.stream().collect(Collectors.groupingBy(RKpiIndicatorTemplatesWeight::getTemplateId));
        records.forEach(kpiIndicatorTemplatePageVo -> {
            List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightListIn = indicatorTemplatesWeightMap.get(kpiIndicatorTemplatePageVo.getId());
            if(CollectionUtil.isNotEmpty(indicatorTemplatesWeightListIn)){
                // 转换成KpiIndicatorTemplatesWeightVo
                List<KpiIndicatorTemplatesWeightVo> kpiIndicatorTemplatesWeightVoList = indicatorTemplatesWeightListIn.stream().map(indicatorTemplatesWeight -> {
                    KpiIndicatorTemplatesWeightVo kpiIndicatorTemplatesWeightVo = new KpiIndicatorTemplatesWeightVo();
                    BeanUtil.copyProperties(indicatorTemplatesWeight, kpiIndicatorTemplatesWeightVo);
                    return kpiIndicatorTemplatesWeightVo;
                }).toList();
                // 取出分类权重
                List<KpiIndicatorTemplatesWeightVo> categoryWeightList = kpiIndicatorTemplatesWeightVoList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY).toList();
                // 取出指标权重
                List<KpiIndicatorTemplatesWeightVo> indicatorWeightList = kpiIndicatorTemplatesWeightVoList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).toList();
                // 指标权重按照分类id进行分组
                Map<Long, List<KpiIndicatorTemplatesWeightVo>> indicatorWeightMap = indicatorWeightList.stream().collect(Collectors.groupingBy(KpiIndicatorTemplatesWeightVo::getCategoryId));
                categoryWeightList.forEach(categoryWeight -> {
                    List<KpiIndicatorTemplatesWeightVo> indicatorWeightListIn = indicatorWeightMap.get(categoryWeight.getId());
                    if(CollectionUtil.isNotEmpty(indicatorWeightListIn)){
                        categoryWeight.setIndicatorTemplatesWeightVoList(indicatorWeightListIn);
                    } else {
                        categoryWeight.setIndicatorTemplatesWeightVoList(Collections.emptyList());
                    }
                });
                kpiIndicatorTemplatePageVo.setIndicatorTemplatesWeightVoList(categoryWeightList);
            } else {
                kpiIndicatorTemplatePageVo.setIndicatorTemplatesWeightVoList(Collections.emptyList());
            }
        });
        return kpiIndicatorTemplatePageVoPage;
    }
}
