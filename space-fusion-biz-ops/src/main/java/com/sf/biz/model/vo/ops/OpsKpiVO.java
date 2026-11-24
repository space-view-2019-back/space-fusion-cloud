package com.sf.biz.model.vo.ops;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 经营管理总览 - 顶部 KPI
 * <p>仅包含已确定统计口径的指标；待回款、剩余应收、风险预警、
 * 在建在运、开票-在建执行等口径未定的指标不在本 VO 中定义。</p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Schema(description = "经营管理总览-顶部KPI（仅已定口径指标）")
@Data
@NoArgsConstructor
public class OpsKpiVO {

    @Schema(description = "项目总数")
    private Long projectTotal;

    @Schema(description = "开拓项目数（project_type=1）")
    private Long developmentProjectCount;

    @Schema(description = "立项项目数（project_type=2）")
    private Long establishedProjectCount;

    @Schema(description = "合同总金额（项目收款合同标的含税金额合计，万元）")
    private BigDecimal contractAmount;

    @Schema(description = "已回款金额（到款通知单合计，万元）")
    private BigDecimal receivedAmount;

    @Schema(description = "未回款金额（合同总金额 - 已回款金额，万元）")
    private BigDecimal unreceivedAmount;

    @Schema(description = "回款率（已回款 / 合同总金额，4位小数；合同额为0时为空）")
    private BigDecimal receiptRate;

}
