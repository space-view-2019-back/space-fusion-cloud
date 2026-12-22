package com.sf.biz.model.bo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 合同节点付款金额聚合结果（按节点维度）
 * </p>
 * <p>
 * 口径与「节点付款额度校验」保持一致：统计该节点下所有未删除的付款单，
 * 含「待确认」（PENDING_CONFIRM）与「已确认」（CONFIRMED）两种状态；
 * 待确认单据同样占用节点可付款额度。
 * </p>
 *
 * @since 2026-12-21
 */
@Data
public class ContractNodePaymentAmountBO implements Serializable {

    /**
     * 合同节点ID
     */
    private Long contractNodeId;

    /**
     * 累计已付款金额（含待确认），单位：万元
     */
    private BigDecimal paidAmount;

    /**
     * 其中待确认金额（PENDING_CONFIRM），单位：万元
     */
    private BigDecimal pendingAmount;
}
