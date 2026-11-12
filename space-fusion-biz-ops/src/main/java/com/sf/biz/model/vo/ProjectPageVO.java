package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目分页查询VO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目分页查询VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageVO {

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long id;

    /**
     * 日期
     * <p>必填；填报日期</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "日期，必填；填报日期")
    private LocalDate creationDate;

    /**
     * 项目名称
     * <p>必填；项目全称</p>
     */
    @Schema(description = "项目名称，必填；项目全称")
    private String projectName;

    /**
     * 项目编号
     * <p>必填；全系统唯一</p>
     */
    @Schema(description = "项目编号，必填；全系统唯一")
    private String projectNumber;

    /**
     * 业务类型
     * <p>必填；字典值</p>
     */
    @Schema(description = "业务类型，必填；字典值")
    private String businessType;

    /**
     * 项目类型属性
     * <p>必填；字典值</p>
     */
    @Schema(description = "项目类型属性，必填；字典值")
    private String projectTypeAttr;

    /**
     * 任务来源
     * <p>必填；委托方或需求提出方，可多个</p>
     */
    @Schema(description = "任务来源，必填；委托方或需求提出方，可多个")
    private List<String> taskSourceList;

    /**
     * 承研单位
     * <p>必填；实际承担研制任务的单位</p>
     */
    @Schema(description = "承研单位，必填；实际承担研制任务的单位")
    private String undertakingUnit;

    /**
     * 项目负责人
     * <p>必填；人员ID</p>
     */
    @Schema(description = "项目负责人人员ID，必填")
    private Long projectLeaderId;

    /**
     * 项目负责人姓名
     */
    @Schema(description = "项目负责人姓名")
    private String projectLeaderName;

    /**
     * 经费渠道
     * <p>必填；经费的出资方向或渠道</p>
     */
    @Schema(description = "经费渠道，必填；经费的出资方向或渠道")
    private String fundingChannel;

    /**
     * 经费概算（万元）
     * <p>必填；项目立项批准的预算总额</p>
     */
    @Schema(description = "经费概算（万元），必填；项目立项批准的预算总额")
    private BigDecimal budgetEstimate;

    /**
     * 预计总成本（万元）
     * <p>必填；测算的项目总成本</p>
     */
    @Schema(description = "预计总成本（万元），必填；测算的项目总成本")
    private BigDecimal estimatedTotalCost;

    /**
     * 研制开始时间
     * <p>必填；须 ≤ 研制结束时间</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "研制开始时间，必填；须 ≤ 研制结束时间")
    private LocalDate devStartDate;

    /**
     * 研制结束时间
     * <p>必填；须 ≥ 研制开始时间</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "研制结束时间，必填；须 ≥ 研制开始时间")
    private LocalDate devEndDate;

    /**
     * 时长（天）
     * <p>必填；研制周期自然天数</p>
     */
    @Schema(description = "时长（天），必填；研制周期自然天数")
    private Integer devDurationDays;

    /**
     * 项目启动时间
     * <p>非必填；默认取研制开始时间</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "项目启动时间，非必填；默认取研制开始时间")
    private LocalDate startTime;

    /**
     * 项目类别
     * <p>必填；字典值</p>
     */
    @Schema(description = "项目类别，必填；字典值")
    private String projectCategory;

    /**
     * 项目类型
     * <p>必填；枚举：1-开拓项目，2-立项项目</p>
     */
    @Schema(description = "项目类型，必填；枚举：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 是否来源于同步数据
     */
    @Schema(description = "是否来源于同步数据")
    private boolean fromSync;

    /**
     * 流程ID
     */
    @Schema(description = "流程ID")
    private Long processId;

    /**
     * 版本ID
     */
    @Schema(description = "版本ID")
    private Long versionId;

    /**
     * 审批状态
     */
    @Schema(description = "审批状态")
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    @Schema(description = "流程锁定")
    private boolean processLock;


}
