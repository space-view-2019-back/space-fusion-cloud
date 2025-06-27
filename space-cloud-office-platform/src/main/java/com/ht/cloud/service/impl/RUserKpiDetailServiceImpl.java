package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.dao.mapper.RUserKpiDetailMapper;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 用户绩效考核详情 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class RUserKpiDetailServiceImpl extends ServiceImpl<RUserKpiDetailMapper, RUserKpiDetail> implements IRUserKpiDetailService {

    @Autowired
    private RUserKpiDetailMapper userKpiDetailMapper;

    @Override
    public Page<KpiUserKpiDetailPageVo> listPage(QueryKpiUserKpiDetailDTO queryDto) {
        return userKpiDetailMapper.listPage(queryDto);
    }
}
