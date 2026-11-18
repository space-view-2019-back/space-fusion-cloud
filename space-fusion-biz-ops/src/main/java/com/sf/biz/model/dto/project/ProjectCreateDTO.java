package com.sf.biz.model.dto.project;

import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 项目创建DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目创建DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCreateDTO {

    /**
     * 日期
     * <p>非必填；不传默认当天。填报日期，用于检索与归集口径</p>
     */
    @Schema(description = "日期，非必填，不传默认当天；填报日期，用于检索与归集口径")
    private LocalDate creationDate;

    /**
     * 项目全称
     * <p>必填；最长 200 字。项目全称，用于立项与合同对应</p>
     */
    @NotBlank(message = "项目全称不能为空")
    @Size(max = 200, message = "项目全称长度不能超过200字符")
    @Schema(description = "项目全称，必填，最长200字；项目全称，用于立项与合同对应", requiredMode = Schema.RequiredMode.REQUIRED)
    private String projectName;

    /**
     * 项目名称
     * <p>必填；最长 100 字；全系统唯一，重复时提示「项目编号已存在」</p>
     */
    @NotBlank(message = "请输入项目名称")
    @Size(max = 100, message = "项目名称长度不能超过100字符")
    @Schema(description = "项目名称，必填，最长100字，全系统唯一", requiredMode = Schema.RequiredMode.REQUIRED)
    private String projectNumber;

    /**
     * 业务类型
     * <p>必填；按公司业务分类归口（领域与属性组合）；传字典值</p>
     */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 100, message = "业务类型长度不能超过100字符")
    @Schema(description = "业务类型，必填；按公司业务分类归口，传字典值", requiredMode = Schema.RequiredMode.REQUIRED)
    private String businessType;

    /**
     * 项目类型属性
     * <p>必填；项目性质分类，与「项目类型」（开拓项目/立项项目）为不同维度；传字典值</p>
     */
    @NotBlank(message = "项目类型属性不能为空")
    @Size(max = 100, message = "项目类型属性长度不能超过100字符")
    @Schema(description = "项目类型属性，必填；传字典值", requiredMode = Schema.RequiredMode.REQUIRED)
    private String projectTypeAttr;

    /**
     * 立项依据
     * <p>必填；最长 500 字。项目立项所依据的合同、批复或任务书，可关联附件</p>
     */
    @NotBlank(message = "立项依据不能为空")
    @Size(max = 500, message = "立项依据长度不能超过500字符")
    @Schema(description = "立项依据，必填，最长500字；项目立项所依据的合同、批复或任务书，可关联附件", requiredMode = Schema.RequiredMode.REQUIRED)
    private String establishmentBasis;

    /**
     * 任务来源
     * <p>必填；至少一项。委托方或需求提出方，可多个；支持选择已有单位或新增自定义单位</p>
     */
    @NotEmpty(message = "任务来源不能为空")
    @Schema(description = "任务来源，必填，至少一项；委托方或需求提出方，可多个", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> taskSourceList;

    /**
     * 承研单位
     * <p>必填；最长 200 字。实际承担研制任务的单位</p>
     */
    @NotBlank(message = "承研单位不能为空")
    @Size(max = 200, message = "承研单位长度不能超过200字符")
    @Schema(description = "承研单位，必填，最长200字；实际承担研制任务的单位", requiredMode = Schema.RequiredMode.REQUIRED)
    private String undertakingUnit;

    /**
     * 项目负责人
     * <p>必填；人员ID。项目第一责任人，创建时绑定，用于审批节点解析、看板与数据范围</p>
     */
    @NotNull(message = "项目负责人不能为空")
    @Schema(description = "项目负责人人员ID，必填；项目第一责任人，用于审批节点解析、看板与数据范围", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectLeaderId;

    /**
     * 经费渠道
     * <p>必填；最长 100 字。经费的出资方向或渠道，可与「任务来源」并存</p>
     */
    @NotBlank(message = "经费渠道不能为空")
    @Size(max = 100, message = "经费渠道长度不能超过100字符")
    @Schema(description = "经费渠道，必填，最长100字；经费的出资方向或渠道", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fundingChannel;

    /**
     * 经费概算（万元）
     * <p>必填；≥0，精度 2 位小数。项目立项批准的预算总额，立项项目作为预算编制的校验参照</p>
     */
    @NotNull(message = "经费概算不能为空")
    @DecimalMin(value = "0", message = "经费概算不能小于0")
    @Digits(integer = 16, fraction = 2, message = "经费概算最多保留2位小数")
    @Schema(description = "经费概算（万元），必填，≥0，最多2位小数；项目立项批准的预算总额", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal budgetEstimate;

    /**
     * 预计总成本（万元）
     * <p>必填；≥0，精度 2 位小数。测算的项目总成本</p>
     */
    @NotNull(message = "预计总成本不能为空")
    @DecimalMin(value = "0", message = "预计总成本不能小于0")
    @Digits(integer = 16, fraction = 2, message = "预计总成本最多保留2位小数")
    @Schema(description = "预计总成本（万元），必填，≥0，最多2位小数；测算的项目总成本", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal estimatedTotalCost;

    /**
     * 预留费用（万元）
     * <p>非必填；不传时按「经费概算 − 预计总成本」自动计算。概算与成本的差额，作为风险及机动预留，允许人工修正</p>
     */
    @Digits(integer = 16, fraction = 2, message = "预留费用最多保留2位小数")
    @Schema(description = "预留费用（万元），非必填；不传时按「经费概算 − 预计总成本」自动计算，允许人工修正")
    private BigDecimal reservedCost;

    /**
     * 研制开始时间
     * <p>必填；须 ≤ 研制结束时间。研制工作正式启动日期</p>
     */
    @NotNull(message = "研制开始时间不能为空")
    @Schema(description = "研制开始时间，必填，须 ≤ 研制结束时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate devStartDate;

    /**
     * 研制结束时间
     * <p>必填；须 ≥ 研制开始时间。研制工作计划完成日期</p>
     */
    @NotNull(message = "研制结束时间不能为空")
    @Schema(description = "研制结束时间，必填，须 ≥ 研制开始时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate devEndDate;

    /**
     * 时长（天）
     * <p>非必填；不传时按「研制结束时间 − 研制开始时间」自动计算（自然日，含首尾两日），允许人工修正</p>
     */
    @Schema(description = "时长（天），非必填；不传时按「研制结束时间 − 研制开始时间」自动计算，允许人工修正")
    private Integer devDurationDays;

    /**
     * 交付物
     * <p>必填；最长 500 字。需向委托方交付的成果或服务</p>
     */
    @NotBlank(message = "交付物不能为空")
    @Size(max = 500, message = "交付物长度不能超过500字符")
    @Schema(description = "交付物，必填，最长500字；需向委托方交付的成果或服务", requiredMode = Schema.RequiredMode.REQUIRED)
    private String deliverables;

    /**
     * 项目启动时间
     * <p>非必填；不传时默认取研制开始时间。项目实际开工或执行启动日期</p>
     */
    @Schema(description = "项目启动时间，非必填，不传时默认取研制开始时间")
    private LocalDate startTime;

    /**
     * 项目类别
     * <p>必填；合同或业务性质分类；传字典值</p>
     */
    @NotBlank(message = "项目类别不能为空")
    @Size(max = 100, message = "项目类别长度不能超过100字符")
    @Schema(description = "项目类别，必填；传字典值", requiredMode = Schema.RequiredMode.REQUIRED)
    private String projectCategory;

    /**
     * 进度安排
     * <p>非必填；最长 1000 字。关键交付节点与质量保障约定</p>
     */
    @Size(max = 1000, message = "进度安排长度不能超过1000字符")
    @Schema(description = "进度安排，非必填，最长1000字；关键交付节点与质量保障约定")
    private String schedulePlan;

    /**
     * 其他需要说明的事项
     * <p>非必填；最长 1000 字。特殊约定、风险提示等补充说明</p>
     */
    @Size(max = 1000, message = "其他需要说明事项长度不能超过1000字符")
    @Schema(description = "其他需要说明的事项，非必填，最长1000字；特殊约定、风险提示等补充说明")
    private String otherNotes;

    /**
     * 附件明细
     * <p>非必填；支持多附件上传，保存时与项目编号关联留痕</p>
     */
    @Valid
    @Schema(description = "附件明细，非必填；支持多附件上传，保存时与项目编号关联留痕")
    private List<AttachmentDTO> attachmentList;

    /**
     * 项目类型
     * <p>必填；决定是否可编制项目预算、默认立项审批链终审人与看板统计分类</p>
     * <p>枚举：1-开拓项目，2-立项项目</p>
     */
    @NotNull(message = "项目类型不能为空")
    @Schema(description = "项目类型，必填；枚举：1-开拓项目，2-立项项目", requiredMode = Schema.RequiredMode.REQUIRED)
    private ProjectTypeEnum projectType;


/*    *//**
     * 审批信息
     * <p>必填；审批流节点</p>
     *//*
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;*/


    /**
     * 附件明细
     */
    @Schema(description = "项目附件明细")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentDTO {

        /**
         * 文件名
         * <p>非必填；最长 255 字</p>
         */
        @Size(max = 255, message = "文件名长度不能超过255字符")
        @Schema(description = "文件名，非必填，最长255字")
        private String fileName;

        /**
         * 文件访问地址
         * <p>必填；文件上传后返回的访问地址</p>
         */
        @NotBlank(message = "附件地址不能为空")
        @Schema(description = "文件访问地址，必填；文件上传后返回的访问地址", requiredMode = Schema.RequiredMode.REQUIRED)
        private String fileUrl;

        /**
         * 文件大小（字节）
         * <p>非必填</p>
         */
        @Schema(description = "文件大小（字节），非必填")
        private Long fileSize;
    }

}
