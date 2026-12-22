package com.sf.biz.model.vo.project;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目进展记录VO
 * <p>同时承载两类进展数据：导入的周进展（{@code source=1}）与手工填报的进展（{@code source=2}）。
 * 手工填报记录带 {@code currentProgress} / {@code nextPlan}，导入记录带 {@code content} 与周区间。</p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Schema(description = "项目进展记录VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectProgressVO {

    /**
     * 记录ID
     */
    @Schema(description = "记录ID")
    private Long id;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 项目代号
     */
    @Schema(description = "项目代号")
    private String projectNumber;

    /**
     * 当期进展
     * <p>手工填报记录有值；导入的周进展为空，改用 {@code content}。</p>
     */
    @Schema(description = "当期进展；手工填报记录有值")
    private String currentProgress;

    /**
     * 下期计划
     * <p>手工填报记录有值；导入的周进展为空。</p>
     */
    @Schema(description = "下期计划；手工填报记录有值")
    private String nextPlan;

    /**
     * 进展内容
     * <p>导入的周进展为该周的工作内容；手工填报记录为空，改用 {@code currentProgress}。</p>
     */
    @Schema(description = "进展内容；导入记录有值")
    private String content;

    /**
     * 周期起始日（含）
     * <p>导入的周进展为该周起始日；手工填报记录取填报日。</p>
     */
    @Schema(description = "周期起始日（含）")
    private LocalDate periodStartDate;

    /**
     * 周期截止日（含）
     * <p>导入的周进展为该周截止日；手工填报记录取填报日。</p>
     */
    @Schema(description = "周期截止日（含）")
    private LocalDate periodEndDate;

    /**
     * 数据来源：1-导入，2-手工填报
     */
    @Schema(description = "数据来源：1-导入，2-手工填报")
    private Integer source;

    /**
     * 填报时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "填报时间")
    private LocalDateTime createdAt;

    /**
     * 填报人ID
     */
    @Schema(description = "填报人ID")
    private Long createdBy;

    /**
     * 填报人姓名
     */
    @Schema(description = "填报人姓名")
    private String createdByName;

}
