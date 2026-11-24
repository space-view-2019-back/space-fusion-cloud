package com.sf.biz.model.vo.ops;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 经营管理总览 - 项目总览明细行
 * <p>列对应大屏「项目总览」表格中当前可计算的列；
 * 健康状态、项目状态（进行中）、财务金额三列口径未定，不在本 VO 中定义。</p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Schema(description = "经营管理总览-项目总览明细行（仅已定口径列）")
@Data
@NoArgsConstructor
public class OpsProjectTableVO {

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目编号（大屏「代号」）")
    private String projectNumber;

    @Schema(description = "项目类型：1-开拓项目，2-立项项目")
    private Integer projectType;

    @Schema(description = "项目类型名称：开拓项目 / 立项项目")
    private String projectTypeLabel;

    @Schema(description = "业务类型（字典值或导入原文）")
    private String businessType;

    @Schema(description = "项目负责人ID")
    private Long projectLeaderId;

    @Schema(description = "项目负责人姓名")
    private String projectLeaderName;

    @Schema(description = "合同额（项目关联的收款合同标的含税金额合计，万元）")
    private BigDecimal contractAmount;

    @Schema(description = "已回款（该项目到款通知单合计，万元）")
    private BigDecimal receivedAmount;

    @Schema(description = "回款率（已回款 / 合同额，4位小数；合同额为0时为空）")
    private BigDecimal receiptRate;

    @Schema(description = "是否已建预算（false 时前端展示「未建预算」）")
    private Boolean budgetCreated;

    @Schema(description = "本年预算数（未建预算时为空）")
    private BigDecimal budgetAmount;

    @Schema(description = "预算完成数（未建预算时为空）")
    private BigDecimal budgetExecAmount;

    @Schema(description = "预算执行率（完成数 / 预算数，4位小数；未建预算或预算数为0时为空）")
    private BigDecimal budgetExecRate;

    /**
     * 预算明细行数，仅用于判定是否已建预算，不对外输出
     */
    @JsonIgnore
    private Integer budgetItemCount;

}
