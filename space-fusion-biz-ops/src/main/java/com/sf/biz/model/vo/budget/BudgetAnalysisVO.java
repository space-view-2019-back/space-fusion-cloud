package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 项目预算完成分析表（按 Excel 口径输出：上年 4 列 + 本年 4 列）
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "项目预算完成分析表")
@Data
@NoArgsConstructor
public class BudgetAnalysisVO {

    @Schema(description = "本年年度")
    private Integer budgetYear;

    @Schema(description = "列定义")
    private List<BudgetAnalysisColumnVO> columns = new ArrayList<>();

    @Schema(description = "合计行")
    private BudgetAnalysisRowVO totals;

    @Schema(description = "明细行（树）")
    private List<BudgetAnalysisRowVO> rows = new ArrayList<>();

}
