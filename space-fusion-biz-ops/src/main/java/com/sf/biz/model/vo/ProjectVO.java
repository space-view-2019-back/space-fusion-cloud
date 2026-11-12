package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ProjectTypeEnum;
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
 * 项目详情VO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目详情VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectVO {

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long id;

    /**
     * 日期
     * <p>必填；单据或立项记录的填报日期</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "日期，必填；单据或立项记录的填报日期")
    private LocalDate creationDate;

    /**
     * 项目名称
     * <p>必填；项目全称，用于立项与合同对应</p>
     */
    @Schema(description = "项目名称，必填；项目全称，用于立项与合同对应")
    private String projectName;

    /**
     * 项目编号
     * <p>必填；全系统唯一，作为财经侧项目对照键</p>
     */
    @Schema(description = "项目编号，必填；全系统唯一，作为财经侧项目对照键")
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
     * 立项依据
     * <p>必填；项目立项所依据的合同、批复或任务书</p>
     */
    @Schema(description = "立项依据，必填；项目立项所依据的合同、批复或任务书")
    private String establishmentBasis;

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
     * 预留费用（万元）
     * <p>必填；人工修正后的生效值</p>
     */
    @Schema(description = "预留费用（万元），必填；人工修正后的生效值")
    private BigDecimal reservedCost;

    /**
     * 预留费用（万元）系统计算值
     */
    @Schema(description = "预留费用（万元）系统计算值")
    private BigDecimal reservedCostCalc;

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
     * <p>必填；人工修正后的生效值</p>
     */
    @Schema(description = "时长（天），必填；人工修正后的生效值")
    private Integer devDurationDays;

    /**
     * 时长（天）系统计算值
     */
    @Schema(description = "时长（天）系统计算值")
    private Integer devDurationDaysCalc;

    /**
     * 交付物
     * <p>必填；需向委托方交付的成果或服务</p>
     */
    @Schema(description = "交付物，必填；需向委托方交付的成果或服务")
    private String deliverables;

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
     * 进度安排
     * <p>非必填；关键交付节点与质量保障约定</p>
     */
    @Schema(description = "进度安排，非必填；关键交付节点与质量保障约定")
    private String schedulePlan;

    /**
     * 其他需要说明的事项
     * <p>非必填；特殊约定、风险提示等补充说明</p>
     */
    @Schema(description = "其他需要说明的事项，非必填；特殊约定、风险提示等补充说明")
    private String otherNotes;

    /**
     * 附件明细
     * <p>非必填；多附件，与项目编号关联留痕</p>
     */
    @Schema(description = "附件明细，非必填；多附件，与项目编号关联留痕")
    private List<AttachmentVO> attachmentList;

    /**
     * 项目类型
     * <p>必填；枚举：1-开拓项目，2-立项项目</p>
     */
    @Schema(description = "项目类型，必填；枚举：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    /**
     * 是否来源于同步数据
     */
    @Schema(description = "是否来源于同步数据")
    private boolean fromSync;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    @Schema(description = "更新人ID")
    private Long updatedBy;

    /**
     * 更新人姓名
     */
    @Schema(description = "更新人姓名")
    private String updatedByName;


    /**
     * 附件明细
     */
    @Schema(description = "项目附件明细")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentVO {

        /**
         * 附件ID
         */
        @Schema(description = "附件ID")
        private Long id;

        /**
         * 文件名
         */
        @Schema(description = "文件名")
        private String fileName;

        /**
         * 文件访问地址
         */
        @Schema(description = "文件访问地址")
        private String fileUrl;

        /**
         * 文件大小（字节）
         */
        @Schema(description = "文件大小（字节）")
        private Long fileSize;
    }
}
