package com.sf.biz.model.bo.budget;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel 解析结果
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
public class BudgetExcelParseResult {

    /**
     * 年度（C2）
     */
    private Integer budgetYear;

    /**
     * 部门（B2）
     */
    private String deptName;

    /**
     * 表头行号（1 起）
     */
    private Integer headerRow;

    /**
     * 本年预算数所在列（1 起）
     */
    private Integer amountColumn;

    /**
     * 完成数所在列（1 起）
     */
    private Integer execColumn;

    /**
     * 解析出的块
     */
    private List<BudgetExcelBlock> blocks = new ArrayList<>();

    /**
     * 警告
     */
    private List<String> warnings = new ArrayList<>();

}
