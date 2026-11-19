package com.sf.biz.model.dto.budget;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BBudgetScheme;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 预算计划查询DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class SchemeQueryDTO extends Page<BBudgetScheme> {

    private String schemeName;

    /**
     * 项目预算模板ID
     */
    private Long budgetTemplateId;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 预算年度
     */
    private Integer budgetYear;

}
