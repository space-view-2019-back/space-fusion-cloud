package com.sf.biz.service;

import com.sf.biz.model.dto.budget.BudgetAnalysisQueryDTO;
import com.sf.biz.model.vo.budget.BudgetAnalysisVO;

/**
 * <p>
 * 项目预算完成分析表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public interface IBBudgetAnalysisService {

    /**
     * 生成分析表：项目类型 → 项目 → 一级科目 → 明细
     *
     * @param dto 查询条件
     * @return 分析表（上年 4 列 + 本年 4 列）
     */
    BudgetAnalysisVO analysis(BudgetAnalysisQueryDTO dto);

}
