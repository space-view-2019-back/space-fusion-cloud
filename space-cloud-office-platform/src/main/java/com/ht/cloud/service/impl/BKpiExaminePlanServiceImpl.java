package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.dao.mapper.BKpiExaminePlanMapper;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageProcessVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageRangeVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBKpiExamineRangeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 考核计划表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class BKpiExaminePlanServiceImpl extends ServiceImpl<BKpiExaminePlanMapper, BKpiExaminePlan> implements IBKpiExaminePlanService {

    @Autowired
    private BKpiExaminePlanMapper kpiExaminePlanMapper;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Override
    public Page<KpiExaminePlanPageVo> listPage(QueryKpiExaminePlanDTO dto) {
        Page<KpiExaminePlanPageVo> kpiExaminePlanPageVoPage = kpiExaminePlanMapper.listPage(dto);
        List<KpiExaminePlanPageVo> records = kpiExaminePlanPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return kpiExaminePlanPageVoPage;
        }
        List<Long> planIdList = records.stream().map(KpiExaminePlanPageVo::getId).toList();

        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().in(BKpiExamineProcess::getExamPlanId, planIdList).list();
        // 复制数据
        List<KpiExaminePlanPageProcessVo> processList = new ArrayList<>();
        for (BKpiExamineProcess kpiExamineProcess : kpiExamineProcessList) {
            KpiExaminePlanPageProcessVo kpiExaminePlanPageProcessVo = new KpiExaminePlanPageProcessVo();
            BeanUtil.copyProperties(kpiExamineProcess, kpiExaminePlanPageProcessVo);
            processList.add(kpiExaminePlanPageProcessVo);
        }
        // 转换成examPlanId->List Map
        Map<Long, List<KpiExaminePlanPageProcessVo>> processListMap = processList.stream().collect(Collectors.groupingBy(KpiExaminePlanPageProcessVo::getExamPlanId));

        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeService.lambdaQuery().in(BKpiExamineRange::getExamPlanId, planIdList).list();
        // 复制数据
        List<KpiExaminePlanPageRangeVo> rangeList = new ArrayList<>();
        for (BKpiExamineRange kpiExamineRange : kpiExamineRangeList) {
            KpiExaminePlanPageRangeVo kpiExaminePlanPageRangeVo = new KpiExaminePlanPageRangeVo();
            BeanUtil.copyProperties(kpiExamineRange, kpiExaminePlanPageRangeVo);
            rangeList.add(kpiExaminePlanPageRangeVo);
        }
        // 转换成examPlanId->List Map
        Map<Long, List<KpiExaminePlanPageRangeVo>> rangeListMap = rangeList.stream().collect(Collectors.groupingBy(KpiExaminePlanPageRangeVo::getExamPlanId));

        // records赋值
        records.forEach(examQuestionBankPageVo -> {
            examQuestionBankPageVo.setProcessList(processListMap.get(examQuestionBankPageVo.getId()));
            examQuestionBankPageVo.setRangeList(rangeListMap.get(examQuestionBankPageVo.getId()));
        });

        return kpiExaminePlanPageVoPage;
    }
}
