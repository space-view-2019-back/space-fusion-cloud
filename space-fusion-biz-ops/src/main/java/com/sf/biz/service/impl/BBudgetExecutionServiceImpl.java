package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.dao.mapper.BBudgetSchemeItemMapper;
import com.sf.biz.model.dto.budget.BudgetExecutionQueryDTO;
import com.sf.biz.model.enums.BudgetExecStatusEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.budget.BudgetExecutionRowVO;
import com.sf.biz.model.vo.budget.BudgetExecutionVO;
import com.sf.biz.service.IBBudgetExecutionService;
import com.sf.biz.util.BudgetAmountUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 预算执行跟踪 服务实现类（只读）
 * </p>
 * <p>
 * 口径：数据全部来自预算导入落库的 b_budget_scheme + b_budget_scheme_item，
 * 按「项目 × 年度」汇总预算数与已执行数，只取金额字段，不区分/不依赖预算模板科目。
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BBudgetExecutionServiceImpl implements IBBudgetExecutionService {

    /**
     * 预算数据口径：1-项目预算，与预算分析表保持一致
     */
    private static final int DEFAULT_DATA_SCOPE = 1;

    /**
     * 项目全称的年度前缀，如「2026年」
     */
    private static final String YEAR_PREFIX_TEMPLATE = "%s年";

    private final BBudgetSchemeItemMapper budgetSchemeItemMapper;

    @Override
    public BudgetExecutionVO list(BudgetExecutionQueryDTO dto) {
        Integer projectType = ObjectUtil.isNull(dto) ? null : dto.getProjectType();
        List<BudgetExecutionRowVO> rows = budgetSchemeItemMapper.selectExecutionRows(DEFAULT_DATA_SCOPE, projectType);

        BudgetExecutionVO result = new BudgetExecutionVO();
        if (CollectionUtil.isEmpty(rows)) {
            result.setTotalBudgetAmount(BigDecimal.ZERO);
            result.setTotalExecAmount(BigDecimal.ZERO);
            result.setTotalBalanceAmount(BigDecimal.ZERO);
            result.setProjectCount(0);
            return result;
        }

        BigDecimal totalBudget = BigDecimal.ZERO;
        BigDecimal totalExec = BigDecimal.ZERO;
        int index = 1;
        for (BudgetExecutionRowVO row : rows) {
            BigDecimal budget = BudgetAmountUtil.nullToZero(row.getBudgetAmount());
            BigDecimal exec = BudgetAmountUtil.nullToZero(row.getExecAmount());
            row.setIndex(index++);
            row.setBudgetAmount(budget);
            row.setExecAmount(exec);
            row.setBalanceAmount(BudgetAmountUtil.diff(budget, exec));
            row.setExecRate(BudgetAmountUtil.rate(budget, exec));
            row.setProjectFullName(buildProjectFullName(row));

            ProjectTypeEnum type = ProjectTypeEnum.fromValue(row.getProjectType());
            if (Objects.nonNull(type)) {
                row.setProjectTypeLabel(typeLabel(type));
            }

            BudgetExecStatusEnum status = BudgetExecStatusEnum.of(budget, exec);
            row.setExecStatus(status.getCode());
            row.setExecStatusName(status.getLabel());

            totalBudget = totalBudget.add(budget);
            totalExec = totalExec.add(exec);
        }

        result.setRows(rows);
        result.setTotalBudgetAmount(totalBudget);
        result.setTotalExecAmount(totalExec);
        result.setTotalBalanceAmount(BudgetAmountUtil.diff(totalBudget, totalExec));
        result.setTotalExecRate(BudgetAmountUtil.rate(totalBudget, totalExec));
        result.setProjectCount((int) rows.stream()
                .map(BudgetExecutionRowVO::getProjectId)
                .filter(Objects::nonNull)
                .distinct()
                .count());
        return result;
    }

    /**
     * 项目全称：项目名称已带年度前缀时不重复拼接
     */
    private String buildProjectFullName(BudgetExecutionRowVO row) {
        String projectName = row.getProjectName();
        if (ObjectUtil.isNull(row.getBudgetYear())) {
            return projectName;
        }
        String yearPrefix = String.format(YEAR_PREFIX_TEMPLATE, row.getBudgetYear());
        if (ObjectUtil.isNull(projectName) || projectName.startsWith(yearPrefix)) {
            return projectName;
        }
        return yearPrefix + projectName;
    }

    /**
     * 本列表口径的项目类型名称：预研项目 = 开拓项目，型号项目 = 立项项目
     */
    private String typeLabel(ProjectTypeEnum type) {
        return ProjectTypeEnum.DEVELOPMENT.equals(type) ? "预研项目" : "型号项目";
    }

}
