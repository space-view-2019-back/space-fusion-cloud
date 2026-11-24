package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;

/**
 * <p>
 * 经营管理总览 服务类（只读）
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
public interface IOpsOverviewService {

    /**
     * 顶部 KPI：项目数、合同总额、已回款、已开票及派生率
     *
     * @return KPI
     */
    OpsKpiVO kpi();

    /**
     * 项目总览明细分页
     *
     * @param queryDTO 查询条件
     * @return 分页明细
     */
    Page<OpsProjectTableVO> projectTable(OpsProjectTableQueryDTO queryDTO);

}
