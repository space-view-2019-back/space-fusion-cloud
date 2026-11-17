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
}
