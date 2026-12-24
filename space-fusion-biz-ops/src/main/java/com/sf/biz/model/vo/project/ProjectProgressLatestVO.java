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
 * 项目最近一期进展VO
 * <p>「导入的周进展」与「手工填报的进展」合并后，每个项目取最近的一条；
 * 进展内容统一落在 {@code currentProgress}（导入记录取周进展内容，手工记录取当期进展），
 * {@code nextPlan} 仅手工填报记录有值。</p>
 *
 * @author Wh
 * @since 2026-12-23
 */
@Schema(description = "项目最近一期进展VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectProgressLatestVO {

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 进展内容
     * <p>导入的周进展取该周工作内容；手工填报记录取「当期进展」。</p>
     */
    @Schema(description = "进展内容；导入记录取周进展内容，手工记录取当期进展")
    private String currentProgress;

    /**
     * 下期计划
     * <p>仅手工填报记录有值；导入的周进展为空。</p>
     */
    @Schema(description = "下期计划；仅手工填报记录有值")
    private String nextPlan;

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
}
