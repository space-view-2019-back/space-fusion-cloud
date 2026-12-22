package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.dto.ops.OpsReceiptQueryDTO;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectReceiptVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;
import com.sf.biz.model.vo.ops.OpsReceiptSummaryVO;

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

    /**
     * 回款统计汇总：合同总金额、年度计划回款、已回款、到期应收款
     * <p>汇总口径 = 命中筛选条件的项目集合的合计，与 {@link #receiptProjectList} 数字一致。</p>
     *
     * @param queryDTO 查询条件
     * @return 汇总金额
     */
    OpsReceiptSummaryVO receiptSummary(OpsReceiptQueryDTO queryDTO);

    /**
     * 回款统计项目明细分页
     *
     * @param queryDTO 查询条件
     * @return 分页明细
     */
    Page<OpsProjectReceiptVO> receiptProjectList(OpsReceiptQueryDTO queryDTO);

}
