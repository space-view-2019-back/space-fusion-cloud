package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目进展填报DTO
 * <p>字段集：项目ID、当期进展、下期计划。</p>
 * <p>填报前置条件：项目状态为「推进中」，且当前登录人为该项目负责人。</p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Schema(description = "项目进展填报DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectProgressReportDTO {

    /**
     * 项目ID
     * <p>必填；待填报进展的项目唯一标识</p>
     */
    @NotNull(message = "项目ID不能为空")
    @Schema(description = "项目ID，必填；待填报进展的项目唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectId;

    /**
     * 当期进展
     * <p>必填；本期的进展说明，最长 2000 字</p>
     */
    @NotBlank(message = "当期进展不能为空")
    @Size(max = 2000, message = "当期进展长度不能超过2000字符")
    @Schema(description = "当期进展，必填；本期的进展说明，最长2000字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String currentProgress;

    /**
     * 下期计划
     * <p>必填；下期的计划安排，最长 2000 字</p>
     */
    @NotBlank(message = "下期计划不能为空")
    @Size(max = 2000, message = "下期计划长度不能超过2000字符")
    @Schema(description = "下期计划，必填；下期的计划安排，最长2000字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nextPlan;

}
