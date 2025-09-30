package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiAllReportDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserProcessProgressDTO;
import com.ht.cloud.model.entity.BUserKpi;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.kpi.KpiUserKpiAllReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiProcessProgressReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiReportPageVo;

/**
 * <p>
 * 用户绩效考核 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface BUserKpiMapper extends BaseMapper<BUserKpi> {
    Page<KpiUserKpiReportPageVo> listPageReport(QueryKpiUserDTO dto);

    Page<KpiUserKpiAllReportPageVo> listPageAllReport(QueryKpiUserKpiAllReportDTO dto);

    Page<KpiUserKpiProcessProgressReportPageVo> listPageProcessProgressReport(QueryKpiUserProcessProgressDTO dto);
}
