package com.sf.biz.model.bo.budget;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel 解析节点（项目编号 → 树）
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
public class BudgetExcelNode {

    /**
     * 行号（1 起）
     */
    private Integer rowNo;

    /**
     * 项目编号（A 列，财务科目编码）
     */
    private String code;

    /**
     * 预算科目（B 列原始名称）
     */
    private String name;

    /**
     * 本年预算数
     */
    private BigDecimal amount;

    /**
     * 完成数（已执行）
     */
    private BigDecimal execAmount;

    /**
     * 子节点
     */
    private List<BudgetExcelNode> children = new ArrayList<>();

}
