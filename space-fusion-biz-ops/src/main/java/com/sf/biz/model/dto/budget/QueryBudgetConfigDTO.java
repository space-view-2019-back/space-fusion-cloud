package com.sf.biz.model.dto.budget;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryBudgetConfigDTO {

    /**
     * 项目预算模板ID（b_budget_template.id）
     */
    @NotNull(message = "预算模板")
    private Long budgetTemplateId;

    /**
     * 项目ID；传了才会带出已填值，并展开动态明细行
     */
    private Long projectId;

    /**
     * 预算年度；传了才会输出「上年」金额列并带出已填值
     */
    private Integer budgetYear;
}
