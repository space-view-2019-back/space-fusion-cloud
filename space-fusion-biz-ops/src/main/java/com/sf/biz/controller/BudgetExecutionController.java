package com.sf.biz.controller;

import com.sf.biz.model.dto.budget.BudgetExecutionQueryDTO;
import com.sf.biz.model.vo.budget.BudgetExecutionVO;
import com.sf.biz.service.IBBudgetExecutionService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预算执行跟踪
 * <p>数据来源：项目预算导入（b_budget_scheme_item）落库的预算数与已执行数，
 * 按「项目 × 年度」汇总，不分页；筛选只按项目类型（全部 / 预研项目 / 型号项目）。</p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Tag(name = "budgetExecutionController", description = "预算执行跟踪")
@Slf4j
@RestController
@RequestMapping("/budget-execution")
@SatPermission(apiDesc = "预算执行跟踪")
@RequiredArgsConstructor
public class BudgetExecutionController {

    private final IBBudgetExecutionService budgetExecutionService;

    /**
     * 预算执行跟踪列表（不分页）
     */
    @Operation(summary = "执行跟踪列表", description = "按项目×年度汇总预算数/已执行/结余/完成率，并返回顶部汇总卡片数据；不分页")
    @PostMapping("/list")
    @SatPermission(apiDesc = "预算执行跟踪列表")
    public CommonResponse<BudgetExecutionVO> list(@RequestBody(required = false) BudgetExecutionQueryDTO dto) {
        return CommonResponse.success(budgetExecutionService.list(dto));
    }

}
