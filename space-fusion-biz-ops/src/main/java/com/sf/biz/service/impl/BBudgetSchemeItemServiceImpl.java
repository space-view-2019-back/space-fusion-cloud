package com.sf.biz.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BBudgetSchemeItemMapper;
import com.sf.biz.model.bo.budget.BudgetAnalysisItemBO;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.service.IBBudgetSchemeItemService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 项目预算明细 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Service
public class BBudgetSchemeItemServiceImpl extends ServiceImpl<BBudgetSchemeItemMapper, BBudgetSchemeItem>
        implements IBBudgetSchemeItemService {

    private static final int DEFAULT_DATA_SCOPE = 1;

    @Override
    public List<BudgetAnalysisItemBO> selectAnalysisItems(Integer budgetYear, Integer dataScope,
                                                          Integer projectType, Long projectId) {
        int year = budgetYear == null ? java.time.LocalDate.now().getYear() : budgetYear;
        int scope = dataScope == null ? DEFAULT_DATA_SCOPE : dataScope;
        return baseMapper.selectAnalysisItems(year, year - 1, scope, projectType, projectId);
    }

    @Override
    public List<BBudgetSchemeItem> listBySchemeId(Long schemeId) {
        return lambdaQuery().eq(BBudgetSchemeItem::getSchemeId, schemeId)
                .orderByAsc(BBudgetSchemeItem::getSort)
                .list();
    }

    @Override
    public List<BBudgetSchemeItem> listByProjectYear(Long projectId, Integer budgetYear) {
        return lambdaQuery().eq(BBudgetSchemeItem::getProjectId, projectId)
                .eq(BBudgetSchemeItem::getBudgetYear, budgetYear)
                .orderByAsc(BBudgetSchemeItem::getSort)
                .list();
    }

}
