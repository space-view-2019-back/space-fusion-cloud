package com.sf.biz.model.vo.budget;

import com.sf.biz.model.entity.BBudgetImportBatch;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 预算导入批次列表项
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "预算导入批次列表项")
@Data
@NoArgsConstructor
public class BudgetImportBatchVO {

    @Schema(description = "批次ID")
    private Long id;

    @Schema(description = "预算年度")
    private Integer budgetYear;

    @Schema(description = "同年度版本号")
    private Integer versionNo;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "表内部门")
    private String deptName;

    @Schema(description = "导入模式：1-整单覆盖，2-仅覆盖出现科目")
    private Integer importMode;

    @Schema(description = "导入模式名称")
    private String importModeName;

    @Schema(description = "状态：1-成功，2-部分成功，3-失败")
    private Integer status;

    @Schema(description = "状态名称")
    private String statusName;

    @Schema(description = "Excel 数据行总数")
    private Integer totalRows;

    @Schema(description = "匹配行数")
    private Integer matchedRows;

    @Schema(description = "跳过行数")
    private Integer skippedRows;

    @Schema(description = "项目数")
    private Integer projectCount;

    @Schema(description = "差异摘要JSON")
    private String diffJson;

    @Schema(description = "错误/警告明细JSON")
    private String errorJson;

    @Schema(description = "导入时间")
    private LocalDateTime createdAt;

    @Schema(description = "导入人ID")
    private Long createdBy;

    public static BudgetImportBatchVO transVO(BBudgetImportBatch batch) {
        BudgetImportBatchVO vo = new BudgetImportBatchVO();
        vo.setId(batch.getId());
        vo.setBudgetYear(batch.getBudgetYear());
        vo.setVersionNo(batch.getVersionNo());
        vo.setFileName(batch.getFileName());
        vo.setDeptName(batch.getDeptName());
        if (batch.getImportMode() != null) {
            vo.setImportMode(batch.getImportMode().getCode());
            vo.setImportModeName(batch.getImportMode().getLabel());
        }
        if (batch.getStatus() != null) {
            vo.setStatus(batch.getStatus().getCode());
            vo.setStatusName(batch.getStatus().getLabel());
        }
        vo.setTotalRows(batch.getTotalRows());
        vo.setMatchedRows(batch.getMatchedRows());
        vo.setSkippedRows(batch.getSkippedRows());
        vo.setProjectCount(batch.getProjectCount());
        vo.setDiffJson(batch.getDiffJson());
        vo.setErrorJson(batch.getErrorJson());
        vo.setCreatedAt(batch.getCreatedAt());
        vo.setCreatedBy(batch.getCreatedBy());
        return vo;
    }

}
