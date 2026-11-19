package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 预算导入结果
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "预算导入结果")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetImportResultVO {

    @Schema(description = "导入批次ID")
    private Long batchId;

    @Schema(description = "同年度版本号")
    private Integer versionNo;

    @Schema(description = "批次状态：1-成功，2-部分成功，3-失败")
    private Integer status;

    @Schema(description = "批次状态名称")
    private String statusName;

    @Schema(description = "结果说明")
    private String message;

    @Schema(description = "导入项目数")
    private Integer importedProjects;

    @Schema(description = "导入行数")
    private Integer importedRows;

    @Schema(description = "跳过行数")
    private Integer skippedRows;

    @Schema(description = "未匹配项目（导入后需先新建项目）")
    private List<String> unmatchedProjects = new ArrayList<>();

    @Schema(description = "警告")
    private List<String> warnings = new ArrayList<>();

}
