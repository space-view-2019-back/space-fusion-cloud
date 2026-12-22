package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.dto.ops.OpsReceiptQueryDTO;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectReceiptVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;
import com.sf.biz.model.vo.ops.OpsReceiptSummaryVO;
import org.apache.ibatis.annotations.Param;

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
    Page<OpsProjectTableVO> selectProjectTable(@Param("query") OpsProjectTableQueryDTO query);

    /**
     * 回款统计汇总（合同总金额 / 年度计划回款 / 已回款 / 到期应收款）
     * <p>参数中不含 IPage，分页插件不拦截；汇总为单行聚合。</p>
     *
     * @param query 查询条件（筛选后的项目集合求和）
     * @return 汇总金额
     */
    OpsReceiptSummaryVO selectReceiptSummary(@Param("query") OpsReceiptQueryDTO query);

    /**
     * 回款统计项目明细分页
     *
     * @param page  分页对象
     * @param query 查询条件
     * @return 分页明细
     */
    Page<OpsProjectReceiptVO> selectProjectReceiptPage(IPage<OpsProjectReceiptVO> page, @Param("query") OpsReceiptQueryDTO query);

}
