package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 预算执行跟踪列表行（一个项目 × 一个年度一行）
 * <p>金额取自导入落库的 b_budget_scheme_item（预算数 / 已执行），不依赖预算模板科目。</p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Schema(description = "预算执行跟踪列表行")
@Data
@NoArgsConstructor
public class BudgetExecutionRowVO {

    @Schema(description = "序号")
    private Integer index;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "预算年度")
    private Integer budgetYear;

    @Schema(description = "项目全称：年份 + 项目名称")
    private String projectFullName;

    @Schema(description = "项目编号")
    private String projectNumber;

    @Schema(description = "项目类型：1-预研项目（开拓），2-型号项目（立项）")
    private Integer projectType;

    @Schema(description = "项目类型名称：预研项目 / 型号项目")
    private String projectTypeLabel;

    @Schema(description = "预算数（万元）")
    private BigDecimal budgetAmount;

    @Schema(description = "已执行（万元）")
    private BigDecimal execAmount;

    @Schema(description = "结余（万元）= 预算数 - 已执行")
    private BigDecimal balanceAmount;

    @Schema(description = "完成率（已执行 / 预算数，4位小数；预算数为0时为空）")
    private BigDecimal execRate;

    @Schema(description = "执行状态：1-未开始，2-未执行，3-执行中，4-已完成")
    private Integer execStatus;

    @Schema(description = "执行状态名称")
    private String execStatusName;

}
