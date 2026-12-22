package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 项目周进展DTO
 * <p>一个周区间的进展内容；导入模板中的「本周工作进展（截至X月X日）」动态列即解析为此结构。</p>
 * <p>周期以「截止日」为准：同一项目同一截止日只保留一条，重复导入按内容覆盖。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Schema(description = "项目周进展DTO")
@Data
public class ProjectWeeklyProgressDTO {

    /**
     * 周期起始日（含）
     * <p>非必填；不传时按「截止日往前 6 天」推算</p>
     */
    @Schema(description = "周期起始日（含），非必填；不传则按截止日往前6天推算")
    private LocalDate periodStartDate;

    /**
     * 周期截止日（含）
     * <p>必填；与项目ID共同构成唯一标识</p>
     */
    @NotNull(message = "周期截止日不能为空")
    @Schema(description = "周期截止日（含），必填")
    private LocalDate periodEndDate;

    /**
     * 周进展内容
     * <p>最长 2000 字；为空的内容不落库</p>
     */
    @Size(max = 2000, message = "周进展内容长度不能超过2000字符")
    @Schema(description = "周进展内容，最长2000字；为空则不落库")
    private String content;

    /**
     * 原始列名
     * <p>仅导入解析回显用，如「本周工作进展（截至12月13日）」；落库时不使用</p>
     */
    @Schema(description = "原始列名，仅导入解析回显用")
    private String headerText;

}
