package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 预算执行跟踪列表（不分页）
 * <p>顶部 4 张卡片取汇总字段：预算执行总额 / 当年已执行 / 资金结余 / 整体执行率。</p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Schema(description = "预算执行跟踪列表")
@Data
@NoArgsConstructor
public class BudgetExecutionVO {

    @Schema(description = "预算执行总额（万元）")
    private BigDecimal totalBudgetAmount;

    @Schema(description = "当年已执行（万元）")
    private BigDecimal totalExecAmount;

    @Schema(description = "资金结余（万元）= 预算执行总额 - 当年已执行")
    private BigDecimal totalBalanceAmount;

    @Schema(description = "整体执行率（已执行 / 预算数，4位小数；预算数为0时为空）")
    private BigDecimal totalExecRate;

    @Schema(description = "项目数")
    private Integer projectCount;

    @Schema(description = "明细行（项目 × 年度）")
    private List<BudgetExecutionRowVO> rows = new ArrayList<>();

}
