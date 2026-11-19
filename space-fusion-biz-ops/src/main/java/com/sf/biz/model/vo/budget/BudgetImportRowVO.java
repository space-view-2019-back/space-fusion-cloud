package com.sf.biz.model.vo.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 预算导入解析行（预览用）
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "预算导入解析行")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetImportRowVO {

    @Schema(description = "Excel 行号")
    private Integer rowNo;

    @Schema(description = "Excel 项目名，如「2026年 QX-1」")
    private String projectName;

    @Schema(description = "系统项目ID")
    private Long projectId;

    @Schema(description = "系统项目编号")
    private String projectCode;

    @Schema(description = "系统项目名称")
    private String systemProjectName;

    @Schema(description = "Excel 一级科目")
    private String subjectName;

    @Schema(description = "命中的模板科目ID")
    private Long configId;

    @Schema(description = "命中的模板科目名")
    private String configName;

    @Schema(description = "动态明细名")
    private String detailName;

    @Schema(description = "本年预算数")
    private BigDecimal amount;

    @Schema(description = "完成数（已执行）")
    private BigDecimal execAmount;

    @Schema(description = "是否匹配成功")
    private Boolean matched;

    @Schema(description = "未匹配原因/提示")
    private String message;

}
