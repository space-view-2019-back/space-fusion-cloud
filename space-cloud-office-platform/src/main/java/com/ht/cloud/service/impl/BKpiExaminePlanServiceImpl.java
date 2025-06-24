package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.dao.mapper.BKpiExaminePlanMapper;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

    @Override
    public Page<KpiExaminePlanPageVo> listPage(QueryKpiExaminePlanDTO dto) {
        return kpiExaminePlanMapper.listPage(dto);
    }
}
