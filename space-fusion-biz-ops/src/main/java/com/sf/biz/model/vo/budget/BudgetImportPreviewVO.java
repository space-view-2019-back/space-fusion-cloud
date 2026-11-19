package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 预算导入预览结果
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "预算导入预览结果")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetImportPreviewVO {

    @Schema(description = "预算年度")
    private Integer budgetYear;

    @Schema(description = "表内部门（Excel B2）")
    private String deptName;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "文件 MD5")
    private String fileMd5;

    @Schema(description = "是否与历史导入文件重复")
    private Boolean duplicateFile;

    @Schema(description = "重复文件提示")
    private String duplicateMessage;

    @Schema(description = "Excel 数据行总数")
    private Integer totalRows;

    @Schema(description = "匹配成功行数")
    private Integer matchedRows;

    @Schema(description = "跳过行数")
    private Integer skippedRows;

    @Schema(description = "涉及项目数")
    private Integer projectCount;

    @Schema(description = "本年预算数合计")
    private BigDecimal totalAmount;

    @Schema(description = "完成数合计")
    private BigDecimal totalExecAmount;

    @Schema(description = "新增行数")
    private Integer newRows;

    @Schema(description = "变更行数")
    private Integer updateRows;

    @Schema(description = "删除行数（整单覆盖时）")
    private Integer deleteRows;

    @Schema(description = "是否可导入")
    private Boolean canImport;

    @Schema(description = "总体提示")
    private String message;

    @Schema(description = "未匹配项目")
    private List<String> unmatchedProjects = new ArrayList<>();

    @Schema(description = "未匹配科目")
    private List<String> unmatchedSubjects = new ArrayList<>();

    @Schema(description = "警告")
    private List<String> warnings = new ArrayList<>();

    @Schema(description = "错误")
    private List<String> errors = new ArrayList<>();

    @Schema(description = "解析行明细")
    private List<BudgetImportRowVO> rows = new ArrayList<>();

}
