package com.sf.biz.model.dto.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目预算完成分析表查询参数
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "项目预算完成分析表查询参数")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BudgetAnalysisQueryDTO {

    @Schema(description = "预算年度（本年）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "预算年度不能为空")
    private Integer budgetYear;

    @Schema(description = "项目类型：1-开拓项目，2-立项项目；不传查全部")
    private Integer projectType;

    @Schema(description = "项目ID；不传查全部")
    private Long projectId;

    @Schema(description = "数据口径：默认1-项目预算")
    private Integer dataScope;

}
