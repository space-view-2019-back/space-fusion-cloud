package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.bo.budget.BudgetAnalysisItemBO;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 项目预算明细 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public interface BBudgetSchemeItemMapper extends BaseMapper<BBudgetSchemeItem> {

    /**
     * 分析表聚合查询：按 项目 × 科目 × 明细 × 年度 汇总
     *
     * @param budgetYear  本年
     * @param lastYear    上年
     * @param dataScope   数据口径
     * @param projectType 项目类型，可空
     * @param projectId   项目ID，可空
     * @return 聚合行
     */
    List<BudgetAnalysisItemBO> selectAnalysisItems(@Param("budgetYear") Integer budgetYear,
                                                   @Param("lastYear") Integer lastYear,
                                                   @Param("dataScope") Integer dataScope,
                                                   @Param("projectType") Integer projectType,
                                                   @Param("projectId") Long projectId);

}
