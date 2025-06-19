package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeDTO;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.dao.mapper.BKpiExamineRangeMapper;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 考核计划范围 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class BKpiExamineRangeServiceImpl extends ServiceImpl<BKpiExamineRangeMapper, BKpiExamineRange> implements IBKpiExamineRangeService {

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void saveData(KpiExamPlanRangeDTO kpiExamPlanRangeDTOS,  List<Long> removeIds) {
        saveOrUpdateBatch(kpiExamPlanRangeDTOS.transEntity());
        if (CollectionUtil.isNotEmpty(removeIds)) {
            removeByIds(removeIds);
        }
    }
}
