package com.sf.biz.model.dto.budget;

import com.sf.biz.model.vo.budget.BudgetConfigPreviewVO;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 预算收款计划
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeCreateDTO {

    /**
     * 项目ID
     */
    protected Long projectId;

    /**
     * 计划名称
     */
    @Size(max = 100, message = "计划名称"+"长度不能超过200字符")
    protected String schemeName;

    /**
     * 预算年度；不传默认当前年度
     */
    protected Integer budgetYear;

    /**
     * 项目预算模板ID（b_budget_template.id）
     */
    @NotNull(message = "请选择预算模板")
    protected Long budgetTemplateId;

    /**
     * 预览JSON回传
     */
    @NotNull
    protected String  schemeJson;

    /**
     * 审批信息
     */
/*    @NotEmpty
    protected List<SfProcessNodeVo> nodeVos;*/

}
