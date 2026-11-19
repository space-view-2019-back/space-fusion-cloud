package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.BudgetImportModeEnum;
import com.sf.biz.model.enums.BudgetImportStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * <p>
 * 预算导入批次：每次导入一条，同年 version_no 递增
 * </p>
 * <p>只存元信息与差异摘要，业务数据仍在 b_budget_scheme / b_budget_scheme_item。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("b_budget_import_batch")
public class BBudgetImportBatch extends BaseEntity {

    /**
     * 预算年度
     */
    private Integer budgetYear;

    /**
     * 同年度版本号，从 1 递增
     */
    private Integer versionNo;

    /**
     * 使用的预算模板ID
     */
    private Long budgetTemplateId;

    /**
     * 表内部门（Excel B2）
     */
    private String deptName;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件 MD5，用于重复文件提示
     */
    private String fileMd5;

    /**
     * 导入模式
     */
    private BudgetImportModeEnum importMode;

    /**
     * 批次状态
     */
    private BudgetImportStatusEnum status;

    /**
     * Excel 数据行总数
     */
    private Integer totalRows;

    /**
     * 匹配并写入行数
     */
    private Integer matchedRows;

    /**
     * 跳过行数
     */
    private Integer skippedRows;

    /**
     * 影响项目数
     */
    private Integer projectCount;

    /**
     * 差异摘要 JSON（新增/变更/删除行数）
     */
    private String diffJson;

    /**
     * 未匹配项目、未匹配科目与警告明细 JSON
     */
    private String errorJson;

}
