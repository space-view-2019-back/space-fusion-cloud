package com.sf.biz.model.vo.ops;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 经营管理总览 - 回款统计汇总
 * <p>口径（金额单位统一「万元」）：</p>
 * <ol>
 *     <li>合同总金额：项目收款合同（contract_nature=RECEIVABLE）的标的含税金额合计；</li>
 *     <li>年度计划回款：合同节点计划时间落在指定年度内的节点金额合计；</li>
 *     <li>已回款：节点收款单中「已确认」的金额合计；</li>
 *     <li>到期应收款：计划时间已到、且系统尚未确认收款的部分，即节点金额扣减该节点已确认收款额（净额，下限 0）。</li>
 * </ol>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "经营管理总览-回款统计汇总")
@Data
@NoArgsConstructor
public class OpsReceiptSummaryVO {

    @Schema(description = "合同总金额（项目收款合同标的含税金额合计，万元）")
    private BigDecimal contractAmount;

    @Schema(description = "年度计划回款（计划时间落在本年度内的合同节点金额合计，万元）")
    private BigDecimal annualPlanAmount;

    @Schema(description = "已回款（节点收款单已确认金额合计，万元）")
    private BigDecimal receivedAmount;

    @Schema(description = "到期应收款（计划时间已到且系统尚未确认收款的部分：节点金额扣减该节点已确认收款额，万元）")
    private BigDecimal dueReceivableAmount;

}
