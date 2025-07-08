package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiIndicatorTemplateDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.dao.mapper.BKpiIndicatorTemplateMapper;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatePageVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatesWeightVo;
import com.ht.cloud.service.IBKpiIndicatorService;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBLevelDictService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;


    @Override
    @Transactional(rollbackFor = Exception.class)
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
        List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().in(RKpiIndicatorTemplatesWeight::getTemplateId, templateIdList).eq(RKpiIndicatorTemplatesWeight::getDelFlag, DeleteFlagEnum.NORMAL).list();
        // 获取分类的id List
        List<Long> categoryAllIdList = indicatorTemplatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取指标的id List
        List<Long> indicatorAllIdList = indicatorTemplatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取分类数据
        List<BLevelDict> levelDictList = levelDictService.lambdaQuery().in(BLevelDict::getId, categoryAllIdList).list();
        // 转成id 对象Map
        Map<Long, BLevelDict> categoryMap = levelDictList.stream().collect(Collectors.toMap(BLevelDict::getId, levelDict -> levelDict));
        // 获取指标数据
        List<BKpiIndicator> kpiIndicatorTemplateList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, indicatorAllIdList).list();
        // 转成id 对象Map
        Map<Long, BKpiIndicator> kpiIndicatorMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicator::getId, kpiIndicatorTemplate -> kpiIndicatorTemplate));

        // 获取所有
        // 按照模板id进行分组
        Map<Long, List<RKpiIndicatorTemplatesWeight>> indicatorTemplatesWeightMap = indicatorTemplatesWeightList.stream().collect(Collectors.groupingBy(RKpiIndicatorTemplatesWeight::getTemplateId));
        records.forEach(kpiIndicatorTemplatePageVo -> {
            List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightListIn = indicatorTemplatesWeightMap.get(kpiIndicatorTemplatePageVo.getId());
            List<KpiIndicatorTemplatesWeightVo> categoryWeightList = makeVoTemplateData(indicatorTemplatesWeightListIn, categoryMap, kpiIndicatorMap);
            kpiIndicatorTemplatePageVo.setIndicatorTemplatesWeightVoList(categoryWeightList);
        });
        return kpiIndicatorTemplatePageVoPage;
    }

    /**
     * 组装分类和分类下指标的信息
     * @param indicatorTemplatesWeightListIn
     * @param categoryMap
     * @param kpiIndicatorMap
     * @return
     */
    public List<KpiIndicatorTemplatesWeightVo> makeVoTemplateData(List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightListIn, Map<Long, BLevelDict> categoryMap, Map<Long, BKpiIndicator> kpiIndicatorMap) {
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
                // 分类数据组装
                BLevelDict bLevelDict = categoryMap.get(categoryWeight.getRefId());
                categoryWeight.setName(bLevelDict.getName());
                categoryWeight.setDescription(bLevelDict.getDescription());

                // 指标数据组装
                List<KpiIndicatorTemplatesWeightVo> indicatorWeightListIn = indicatorWeightMap.get(categoryWeight.getId());
                if(CollectionUtil.isNotEmpty(indicatorWeightListIn)){
                    indicatorWeightListIn.forEach(indicatorWeight -> {
                        BKpiIndicator kpiIndicatorIn = kpiIndicatorMap.get(indicatorWeight.getRefId());
                        indicatorWeight.setName(kpiIndicatorIn.getName());
                        indicatorWeight.setDescription(kpiIndicatorIn.getDescription());
                        indicatorWeight.setScoreMin(kpiIndicatorIn.getScoreMin());
                        indicatorWeight.setScoreMax(kpiIndicatorIn.getScoreMax());
                    });
                    categoryWeight.setIndicatorTemplatesWeightVoList(indicatorWeightListIn);
                } else {
                    categoryWeight.setIndicatorTemplatesWeightVoList(Collections.emptyList());
                }
            });
            return categoryWeightList;
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteData(Long id) {
        boolean removeTemplate = this.lambdaUpdate()
                .eq(BKpiIndicatorTemplate::getId, id)
                .set(BKpiIndicatorTemplate::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if(!removeTemplate){
            throw new InvalidParamException("删除模板失败");
        }
        boolean removeTemplateWeight = kpiIndicatorTemplatesWeightService.lambdaUpdate()
                .eq(RKpiIndicatorTemplatesWeight::getTemplateId, id)
                .set(RKpiIndicatorTemplatesWeight::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if(!removeTemplateWeight){
            throw new InvalidParamException("删除模板权重失败");
        }
        return CommonResponse.success();
    }

    @Override
    public Map<String, Long> dataMap() {
        return lambdaQuery().list().stream().collect(Collectors.toMap(BKpiIndicatorTemplate::getHrId,BKpiIndicatorTemplate::getId,(e1, e2)->e1));
    }
}
