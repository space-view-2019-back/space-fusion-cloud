package com.sf.biz.controller;

import com.sf.biz.model.dto.budget.BudgetAnalysisQueryDTO;
import com.sf.biz.model.vo.budget.BudgetAnalysisVO;
import com.sf.biz.service.IBBudgetAnalysisService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目预算完成分析表
 * <p>按 Excel 口径输出：上年 4 列（预算数/完成数/差额/完成率）+ 本年 4 列，
 * 树形行为 项目类型 → 项目 → 一级科目 → 明细。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Tag(name = "budgetAnalysisController", description = "项目预算完成分析表")
@Slf4j
@RestController
@RequestMapping("/budget-analysis")
@SatPermission(apiDesc = "项目预算完成分析")
@RequiredArgsConstructor
public class BudgetAnalysisController {

    private final IBBudgetAnalysisService budgetAnalysisService;

    /**
     * 分析表
     */
    @Operation(summary = "完成分析表", description = "按年度输出预算/完成/差额/完成率，上年数据取 year-1")
    @PostMapping("/table")
    @SatPermission(apiDesc = "完成分析表")
    public CommonResponse<BudgetAnalysisVO> table(@RequestBody @Valid BudgetAnalysisQueryDTO dto) {
        return CommonResponse.success(budgetAnalysisService.analysis(dto));
    }

}
