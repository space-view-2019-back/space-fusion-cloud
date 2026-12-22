package com.sf.biz.model.vo.project;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目周进展VO
 * <p>「按项目ID查询进展列表」接口的返回元素，同时承载两类进展数据：
 * 导入的周进展（{@code source=1}）与手工填报的进展（{@code source=2}）。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Schema(description = "项目周进展VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectWeeklyProgressVO {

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
     * 项目代号快照
     */
    @Schema(description = "项目代号")
    private String projectNumber;

    /**
     * 周期起始日（含）
     */
    @Schema(description = "周期起始日（含）")
    private LocalDate periodStartDate;

    /**
     * 周期截止日（含）
     */
    @Schema(description = "周期截止日（含）")
    private LocalDate periodEndDate;

    /**
     * 周进展内容
     * <p>导入的周进展为该周的工作内容；手工填报记录为「当期进展」。</p>
     */
    @Schema(description = "周进展内容；导入为该周工作内容，手工填报为当期进展")
    private String content;

    /**
     * 下期计划
     * <p>仅手工填报记录有值（{@code source=2}）；导入的周进展为空。</p>
     */
    @Schema(description = "下期计划；仅手工填报记录有值")
    private String nextPlan;

    /**
     * 周期序号
     */
    @Schema(description = "周期序号")
    private Integer sortNo;

    /**
     * 数据来源：1-导入，2-手工填报
     */
    @Schema(description = "数据来源：1-导入，2-手工填报")
    private Integer source;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    @Schema(description = "创建人ID")
    private Long createdBy;

    /**
     * 创建人姓名
     */
    @Schema(description = "创建人姓名")
    private String createdByName;

}
