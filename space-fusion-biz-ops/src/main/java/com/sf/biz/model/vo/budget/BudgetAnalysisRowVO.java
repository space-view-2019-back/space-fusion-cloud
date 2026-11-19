package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目预算完成分析表行
 * <p>树形结构：项目类型 → 项目 → 一级科目 → 明细。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "项目预算完成分析表行")
@Data
@NoArgsConstructor
public class BudgetAnalysisRowVO {

    @Schema(description = "行唯一标识")
    private String rowId;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "层级：1-项目类型，2-项目，3-一级科目，4-明细")
    private Integer level;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目类型：1-开拓项目，2-立项项目")
    private Integer projectType;

    @Schema(description = "模板科目ID")
    private Long configId;

    @Schema(description = "明细名")
    private String detailName;

    @Schema(description = "本年预算数")
    private BigDecimal amount;

    @Schema(description = "本年完成数")
    private BigDecimal execAmount;

    @Schema(description = "本年差额 = 预算数 - 完成数")
    private BigDecimal diffAmount;

    @Schema(description = "本年完成率 = 完成数 / 预算数，保留 4 位")
    private BigDecimal rate;

    @Schema(description = "上年预算数")
    private BigDecimal lastAmount;

    @Schema(description = "上年完成数")
    private BigDecimal lastExecAmount;

    @Schema(description = "上年差额")
    private BigDecimal lastDiffAmount;

    @Schema(description = "上年完成率")
    private BigDecimal lastRate;

    @Schema(description = "子节点")
    private List<BudgetAnalysisRowVO> children = new ArrayList<>();

}
