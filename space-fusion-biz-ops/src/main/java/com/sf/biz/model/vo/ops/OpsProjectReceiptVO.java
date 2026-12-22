package com.sf.biz.model.vo.ops;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 经营管理总览 - 回款统计项目明细行
 * <p>口径与 {@link OpsReceiptSummaryVO} 一致，仅聚合维度由全公司下沉到单个项目。</p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "经营管理总览-回款统计项目明细行")
@Data
@NoArgsConstructor
public class OpsProjectReceiptVO {

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目编号（大屏「代号」）")
    private String projectNumber;

    @Schema(description = "项目状态类型：1-市场开拓，2-签约转化（在研）")
    private Integer projectType;

    @Schema(description = "项目状态类型名称：市场开拓 / 签约转化")
    private String projectTypeLabel;

    @Schema(description = "项目负责人ID")
    private Long projectLeaderId;

    @Schema(description = "项目负责人姓名")
    private String projectLeaderName;

    @Schema(description = "合同总金额（该项目收款合同标的含税金额合计，万元）")
    private BigDecimal contractAmount;

    @Schema(description = "年度计划回款（该项目计划时间落在本年度内的合同节点金额合计，万元）")
    private BigDecimal annualPlanAmount;

    @Schema(description = "已回款（该项目节点收款单已确认金额合计，万元）")
    private BigDecimal receivedAmount;

    @Schema(description = "到期应收款（该项目计划时间已到且系统尚未确认收款的部分：节点金额扣减该节点已确认收款额，万元）")
    private BigDecimal dueReceivableAmount;

}
