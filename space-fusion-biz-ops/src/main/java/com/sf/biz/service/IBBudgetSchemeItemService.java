package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.bo.budget.BudgetAnalysisItemBO;
import com.sf.biz.model.entity.BBudgetSchemeItem;

import java.util.List;

/**
 * <p>
 * 项目预算明细 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public interface IBBudgetSchemeItemService extends IService<BBudgetSchemeItem> {

    /**
     * 分析表聚合查询
     *
     * @param budgetYear  本年
     * @param dataScope   数据口径
     * @param projectType 项目类型，可空
     * @param projectId   项目ID，可空
     * @return 聚合行
     */
    List<BudgetAnalysisItemBO> selectAnalysisItems(Integer budgetYear, Integer dataScope,
                                                   Integer projectType, Long projectId);

    /**
     * 查询一张单据的明细
     *
     * @param schemeId 单据ID
     * @return 明细列表
     */
    List<BBudgetSchemeItem> listBySchemeId(Long schemeId);

    /**
     * 查询一张单据的明细（含已删除，不区分）
     *
     * @param projectId  项目ID
     * @param budgetYear 年度
     * @return 明细列表
     */
    List<BBudgetSchemeItem> listByProjectYear(Long projectId, Integer budgetYear);

}
