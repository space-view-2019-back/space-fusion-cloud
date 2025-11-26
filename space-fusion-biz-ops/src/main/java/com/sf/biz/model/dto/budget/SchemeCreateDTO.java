package com.sf.biz.model.dto.budget;

import com.sf.biz.model.enums.BudgetTypeEnum;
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
     * 预算类型：0 项目  1部门
     */
    @NotNull
    protected BudgetTypeEnum budgetType;

    /**
     * 预览JSON回传
     */
    @NotNull
    protected String  schemeJson;

    /**
     * 审批信息
     */
    @NotEmpty
    protected List<SfProcessNodeVo> nodeVos;

}
