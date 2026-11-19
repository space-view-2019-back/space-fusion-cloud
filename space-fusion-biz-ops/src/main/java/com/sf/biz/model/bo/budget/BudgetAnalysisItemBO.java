package com.sf.biz.model.bo.budget;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 项目预算完成分析表聚合行（SQL 查询结果）
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
public class BudgetAnalysisItemBO {

    private Long projectId;

    private String projectName;

    private String projectNumber;

    private Integer projectType;

    private Long configId;

    private String configName;

    private String configPath;

    private String detailName;

    private Integer budgetYear;

    private BigDecimal amount;

    private BigDecimal execAmount;

}
