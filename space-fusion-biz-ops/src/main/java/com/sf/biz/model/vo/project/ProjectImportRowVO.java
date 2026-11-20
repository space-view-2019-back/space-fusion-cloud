package com.sf.biz.model.vo.project;

import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 项目导入解析行
 * <p>字段名与 {@link com.sf.biz.model.dto.project.ProjectCreateDTO} 保持一致（驼峰），
 * 前端可直接取用填充项目草稿，不落库。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Schema(description = "项目导入解析行，字段与项目创建DTO一致")
@Data
public class ProjectImportRowVO {

    /**
     * Excel 行号（从 1 开始，便于前端定位）
     */
    @Schema(description = "Excel 行号")
    private Integer rowNum;

    /**
     * 日期（模板列名：日期）
     */
    @Schema(description = "日期")
    private LocalDate creationDate;

    /**
     * 项目全称（模板列名：项目全称）
     */
    @Schema(description = "项目全称")
    private String projectName;

    /**
     * 项目名称，对应系统项目编号（模板列名：项目名称）
     */
    @Schema(description = "项目名称，对应系统项目编号 projectNumber")
    private String projectNumber;

    /**
     * 业务类型（中文原文）
     */
    @Schema(description = "业务类型，中文原文")
    private String businessType;

    /**
     * 项目类型属性（中文原文）
     */
    @Schema(description = "项目类型属性，中文原文")
    private String projectTypeAttr;

    /**
     * 立项依据
     */
    @Schema(description = "立项依据")
    private String establishmentBasis;

    /**
     * 任务来源
     */
    @Schema(description = "任务来源")
    private List<String> taskSourceList;

    /**
     * 承研单位
     */
    @Schema(description = "承研单位")
    private String undertakingUnit;

    /**
     * 项目负责人姓名（模板填写真实姓名）
     */
    @Schema(description = "项目负责人姓名，模板填写的真实姓名原文")
    private String projectLeaderName;

    /**
     * 经费渠道
     */
    @Schema(description = "经费渠道")
    private String fundingChannel;

    /**
     * 经费概算（万元）
     */
    @Schema(description = "经费概算（万元）")
    private BigDecimal budgetEstimate;

    /**
     * 预计总成本（万元）
     */
    @Schema(description = "预计总成本（万元）")
    private BigDecimal estimatedTotalCost;

    /**
     * 预留费用（万元）
     */
    @Schema(description = "预留费用（万元）")
    private BigDecimal reservedCost;

    /**
     * 研制开始时间
     */
    @Schema(description = "研制开始时间")
    private LocalDate devStartDate;

    /**
     * 研制结束时间
     */
    @Schema(description = "研制结束时间")
    private LocalDate devEndDate;

    /**
     * 时长（天）
     */
    @Schema(description = "时长（天）")
    private Integer devDurationDays;

    /**
     * 交付物
     */
    @Schema(description = "交付物")
    private String deliverables;

    /**
     * 项目启动时间
     */
    @Schema(description = "项目启动时间")
    private LocalDate startTime;

    /**
     * 进度安排
     */
    @Schema(description = "进度安排")
    private String schedulePlan;

    /**
     * 其他需要说明的事项
     */
    @Schema(description = "其他需要说明的事项")
    private String otherNotes;

    /**
     * 项目类型：1-开拓项目，2-立项项目
     */
    @Schema(description = "项目类型：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

}
