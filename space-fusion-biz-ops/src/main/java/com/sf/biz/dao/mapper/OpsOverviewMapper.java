package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;

/**
 * <p>
 * 经营管理总览 Mapper（只读聚合）
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
public interface OpsOverviewMapper {

    /**
     * 顶部 KPI 聚合
     *
     * @return KPI 原始聚合值（率与差额由服务层计算）
     */
    OpsKpiVO selectKpi();

    /**
     * 项目总览明细分页
     *
     * @param queryDTO 查询条件
     * @return 分页明细
     */
    Page<OpsProjectTableVO> selectProjectTable(OpsProjectTableQueryDTO queryDTO);

}
