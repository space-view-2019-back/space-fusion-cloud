package com.sf.biz.model.dto.budget;

import com.sf.biz.model.enums.BudgetTypeEnum;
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
     * 预算类型：0 项目  1部门
     */
    @NotNull
    private BudgetTypeEnum budgetType;
}
