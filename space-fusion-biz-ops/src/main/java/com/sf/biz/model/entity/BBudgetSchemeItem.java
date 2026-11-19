package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.BudgetItemSourceEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * <p>
 * 项目预算明细：一个项目 × 年度 × 一级科目（+ 动态明细）一行
 * </p>
 * <p>
 * 模板只到一级科目；二级明细（材料费-星敏感器等）由模板科目的 allow_detail 承载，
 * 作为填报数据落本表，不污染模板科目树。
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("b_budget_scheme_item")
public class BBudgetSchemeItem extends BaseEntity {

    /**
     * 预算单据ID（b_budget_scheme.id）
     */
    private Long schemeId;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 预算年度
     */
    private Integer budgetYear;

    /**
     * 项目预算模板ID
     */
    private Long budgetTemplateId;

    /**
     * 命中的模板科目（一级科目）ID
     */
    private Long configId;

    /**
     * 科目路径快照，如「材料费」「材料费/星敏感器」
     */
    private String configPath;

    /**
     * 动态明细名，如「星敏感器」；为空表示直接挂在一级科目上
     */
    private String detailName;

    /**
     * 层级：2 = 一级科目 + 明细，1 = 仅一级科目
     */
    private Integer level;

    /**
     * 本年预算数
     */
    private BigDecimal amount;

    /**
     * 完成数（已执行），一期只取导入 Excel 的静态快照
     */
    private BigDecimal execAmount;

    /**
     * 数据来源：1-Excel导入，2-手工填报
     */
    private BudgetItemSourceEnum source;

    /**
     * 最近一次写入的导入批次ID
     */
    private Long importBatchId;

    /**
     * 排序
     */
    private Integer sort;

}
